import { QueryClient } from '@tanstack/react-query'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { CHAVE_SESSAO, limparSessaoNoCache } from '@/lib/sessao'

import { preCarregarRota, preCarregarRotas } from './preCarregamento'

const fetchMock = vi.fn<typeof fetch>()

function urlsChamadas() {
  return fetchMock.mock.calls.map(([url]) => String(url).split('?')[0])
}

describe('preCarregamento', () => {
  let queryClient: QueryClient

  beforeEach(() => {
    queryClient = new QueryClient({ defaultOptions: { queries: { staleTime: 30_000, retry: false } } })
    fetchMock.mockImplementation(async () => new Response('{}', { status: 200 }))
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    fetchMock.mockReset()
    vi.unstubAllGlobals()
  })

  it('busca os dados da página e não repete enquanto estão recentes', async () => {
    await preCarregarRota(queryClient, '/disponibilidade')
    await preCarregarRota(queryClient, '/disponibilidade')

    expect(urlsChamadas()).toEqual(['/api/v1/veiculos', '/api/v1/veiculos/disponibilidade'])
  })

  it('segue para a próxima página quando uma falha', async () => {
    fetchMock.mockImplementationOnce(async () => new Response('{}', { status: 500 }))

    await preCarregarRotas(queryClient, ['/clientes', '/locacoes'], new AbortController().signal)

    expect(urlsChamadas()).toEqual(['/api/v1/clientes', '/api/v1/locacoes'])
  })

  it('para quando a tela é desmontada', async () => {
    const controle = new AbortController()
    fetchMock.mockImplementationOnce(async () => {
      controle.abort()
      return new Response('{}', { status: 200 })
    })

    await preCarregarRotas(queryClient, ['/clientes', '/locacoes'], controle.signal)

    expect(urlsChamadas()).toEqual(['/api/v1/clientes'])
  })

  it('para quando a sessão é encerrada', async () => {
    queryClient.setQueryData(CHAVE_SESSAO, { id: 1 })
    fetchMock.mockImplementationOnce(async () => {
      limparSessaoNoCache(queryClient)
      return new Response('{}', { status: 200 })
    })

    await preCarregarRotas(queryClient, ['/clientes', '/locacoes'], new AbortController().signal)

    expect(urlsChamadas()).toEqual(['/api/v1/clientes'])
  })
})
