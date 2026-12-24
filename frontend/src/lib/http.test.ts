import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ApiError, http, registrarSessaoExpirada } from './http'

function limparCookies() {
  for (const parte of document.cookie.split(';')) {
    const nome = parte.split('=')[0]?.trim()
    if (nome) {
      document.cookie = `${nome}=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/`
    }
  }
}

function respostaJson(status: number, corpo: unknown) {
  return new Response(JSON.stringify(corpo), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

describe('http', () => {
  const fetchMock = vi.fn<typeof fetch>()

  beforeEach(() => {
    limparCookies()
    registrarSessaoExpirada(null)
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    registrarSessaoExpirada(null)
    vi.unstubAllGlobals()
  })

  it('envia credentials same-origin e não envia X-XSRF-TOKEN em requisições GET', async () => {
    document.cookie = 'XSRF-TOKEN=token-teste; path=/'
    fetchMock.mockResolvedValueOnce(respostaJson(200, { ok: true }))

    await http('/clientes')

    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/v1/clientes')
    expect(init?.credentials).toBe('same-origin')
    expect(init?.headers).toBeUndefined()
  })

  it.each(['POST', 'PUT', 'PATCH', 'DELETE'] as const)(
    'envia X-XSRF-TOKEN lido do cookie XSRF-TOKEN em requisições %s',
    async (method) => {
      document.cookie = 'OUTRO=valor; path=/'
      document.cookie = 'XSRF-TOKEN=token%2Fcom%2Bbarra; path=/'
      fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }))

      await http('/clientes/1', { method, body: method === 'DELETE' ? undefined : { nome: 'Teste' } })

      const [, init] = fetchMock.mock.calls[0]
      expect(init?.credentials).toBe('same-origin')
      expect(init?.headers).toMatchObject({ 'X-XSRF-TOKEN': 'token/com+barra' })
    },
  )

  it('notifica sessão expirada ao receber 401 em rota protegida e lança ApiError', async () => {
    const aoExpirar = vi.fn()
    registrarSessaoExpirada(aoExpirar)
    fetchMock.mockResolvedValueOnce(respostaJson(401, { status: 401, detail: 'Faça login para continuar.' }))

    await expect(http('/clientes')).rejects.toMatchObject({
      name: 'ApiError',
      status: 401,
      message: 'Faça login para continuar.',
    } satisfies Partial<ApiError>)

    expect(aoExpirar).toHaveBeenCalledTimes(1)
  })

  it.each(['/auth/me', '/auth/login', '/auth/cadastro', '/auth/logout'])(
    'não dispara sessão expirada quando %s responde 401',
    async (caminho) => {
      const aoExpirar = vi.fn()
      registrarSessaoExpirada(aoExpirar)
      fetchMock.mockResolvedValueOnce(respostaJson(401, { status: 401, detail: 'E-mail ou senha inválidos.' }))

      const method = caminho === '/auth/me' ? 'GET' : 'POST'
      await expect(http(caminho, { method })).rejects.toBeInstanceOf(ApiError)
      expect(aoExpirar).not.toHaveBeenCalled()
    },
  )

  describe('tempo limite', () => {
    beforeEach(() => {
      // Simula um servidor que nunca responde: só termina quando o sinal é abortado.
      fetchMock.mockImplementationOnce(
        (_url, init) =>
          new Promise((_resolve, reject) => {
            init?.signal?.addEventListener('abort', () => reject(init.signal?.reason))
          }),
      )
    })

    it('lança ApiError quando o servidor não responde dentro do tempo limite', async () => {
      const { signal } = new AbortController()

      await expect(http('/auth/me', { signal, tempoLimiteMs: 10 })).rejects.toMatchObject({
        name: 'ApiError',
        status: 0,
        message: 'O servidor demorou demais para responder. Tente novamente.',
      } satisfies Partial<ApiError>)
    })

    it('mantém o cancelamento do chamador como AbortError', async () => {
      const controle = new AbortController()
      const requisicao = http('/auth/me', { signal: controle.signal, tempoLimiteMs: 60_000 })
      controle.abort()

      await expect(requisicao).rejects.toMatchObject({ name: 'AbortError' })
    })
  })
})
