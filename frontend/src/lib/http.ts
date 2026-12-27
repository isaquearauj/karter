/**
 * Cliente HTTP único da aplicação. Toda chamada à API passa por aqui, para que
 * o tratamento de erro (Problem Details, RFC 9457), o cabeçalho CSRF e o aviso
 * de sessão expirada fiquem em um só lugar.
 */

const BASE_URL = '/api/v1'
const METODOS_COM_CSRF = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])
const CAMINHOS_SEM_EXPIRAR_SESSAO = new Set(['/auth/me', '/auth/login', '/auth/cadastro', '/auth/logout'])

export interface ErroDeCampo {
  campo: string
  mensagem: string
}

export class ApiError extends Error {
  readonly status: number
  readonly errosDeCampo: ErroDeCampo[]

  constructor(status: number, mensagem: string, errosDeCampo: ErroDeCampo[] = []) {
    super(mensagem)
    this.name = 'ApiError'
    this.status = status
    this.errosDeCampo = errosDeCampo
  }
}

/** O servidor não respondeu dentro de `tempoLimiteMs`. */
export class TempoEsgotadoError extends ApiError {
  constructor() {
    super(0, 'O servidor demorou demais para responder. Tente novamente.')
  }
}

const MENSAGEM_PADRAO = 'Não foi possível concluir a operação. Tente novamente.'

type Parametros = Record<string, string | number | undefined>

interface Opcoes {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  params?: Parametros
  body?: unknown
  signal?: AbortSignal
  /** Tempo máximo de espera. Sem valor, vale o limite do navegador ou do proxy. */
  tempoLimiteMs?: number
}

let aoExpirarSessao: (() => void) | null = null

/** Registra a ação global executada quando uma rota protegida responde 401. */
export function registrarSessaoExpirada(handler: (() => void) | null) {
  aoExpirarSessao = handler
}

function lerCookie(nome: string): string | null {
  if (typeof document === 'undefined' || !document.cookie) return null
  const prefixo = `${nome}=`
  for (const parte of document.cookie.split(';')) {
    const item = parte.trim()
    if (item.startsWith(prefixo)) {
      const valor = item.slice(prefixo.length)
      try {
        return decodeURIComponent(valor)
      } catch {
        return valor
      }
    }
  }
  return null
}

function montarUrl(caminho: string, params?: Parametros) {
  const query = new URLSearchParams()
  for (const [chave, valor] of Object.entries(params ?? {})) {
    if (valor !== undefined && valor !== '') query.set(chave, String(valor))
  }
  const sufixo = query.size > 0 ? `?${query}` : ''
  return `${BASE_URL}${caminho}${sufixo}`
}

/** Compara pelo nome, e não por `instanceof DOMException`, que falha entre contextos (ex.: jsdom e Node). */
function nomeDoErro(erro: unknown): string | undefined {
  return typeof erro === 'object' && erro !== null && 'name' in erro ? String(erro.name) : undefined
}

function montarSinal({ signal, tempoLimiteMs }: Opcoes): AbortSignal | undefined {
  if (tempoLimiteMs === undefined) return signal
  const limite = AbortSignal.timeout(tempoLimiteMs)
  return signal ? AbortSignal.any([signal, limite]) : limite
}

function montarCabecalhos(metodo: string, temCorpo: boolean): Record<string, string> | undefined {
  const cabecalhos: Record<string, string> = {}
  if (temCorpo) {
    cabecalhos['Content-Type'] = 'application/json'
  }
  if (METODOS_COM_CSRF.has(metodo)) {
    const tokenCsrf = lerCookie('XSRF-TOKEN')
    if (tokenCsrf) {
      cabecalhos['X-XSRF-TOKEN'] = tokenCsrf
    }
  }
  return Object.keys(cabecalhos).length > 0 ? cabecalhos : undefined
}

export async function http<T>(caminho: string, opcoes: Opcoes = {}): Promise<T> {
  const metodo = opcoes.method ?? 'GET'
  let resposta: Response
  try {
    resposta = await fetch(montarUrl(caminho, opcoes.params), {
      method: metodo,
      credentials: 'same-origin',
      headers: montarCabecalhos(metodo, opcoes.body !== undefined),
      body: opcoes.body === undefined ? undefined : JSON.stringify(opcoes.body),
      signal: montarSinal(opcoes),
    })
  } catch (erro) {
    const nome = nomeDoErro(erro)
    if (nome === 'AbortError') throw erro
    if (nome === 'TimeoutError') {
      throw new TempoEsgotadoError()
    }
    throw new ApiError(0, 'Sem conexão com o servidor. Verifique se a API está no ar.')
  }

  if (!resposta.ok) {
    const problema = await resposta.json().catch(() => null)
    const caminhoBase = caminho.split('?')[0]
    if (resposta.status === 401 && !CAMINHOS_SEM_EXPIRAR_SESSAO.has(caminhoBase)) {
      aoExpirarSessao?.()
    }
    throw new ApiError(resposta.status, problema?.detail ?? MENSAGEM_PADRAO, problema?.erros ?? [])
  }

  if (resposta.status === 204) return undefined as T
  return (await resposta.json()) as T
}

/** Mensagem segura para exibir ao usuário a partir de qualquer erro. */
export function mensagemDeErro(erro: unknown) {
  return erro instanceof ApiError ? erro.message : MENSAGEM_PADRAO
}
