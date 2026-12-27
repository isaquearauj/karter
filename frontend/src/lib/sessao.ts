import { type QueryClient, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { ApiError, http, TempoEsgotadoError } from '@/lib/http'

export type PerfilUsuario = 'ADMIN' | 'FUNCIONARIO'

export interface UsuarioLogado {
  id: number
  nome: string
  email: string
  perfil: PerfilUsuario
}

export const CHAVE_SESSAO = ['auth', 'me'] as const

/** Limite de cada tentativa: evita que uma requisição presa deixe a espera indefinida. */
const TEMPO_LIMITE_SESSAO_MS = 90_000
const MAX_NOVAS_TENTATIVAS_SESSAO = 2
const STATUS_SERVIDOR_INICIANDO = new Set([502, 503, 504])

/**
 * A API gratuita da demo pode levar mais de 90 s para acordar. Enquanto o erro indicar que ela
 * está iniciando, tenta de novo sozinho em vez de pedir que a pessoa clique.
 */
export function deveTentarSessaoDeNovo(falhas: number, erro: unknown): boolean {
  const iniciando =
    erro instanceof TempoEsgotadoError ||
    (erro instanceof ApiError && STATUS_SERVIDOR_INICIANDO.has(erro.status))
  return iniciando && falhas < MAX_NOVAS_TENTATIVAS_SESSAO
}

export const MENSAGEM_SESSAO_EXPIRADA = 'Sua sessão expirou. Entre novamente.'

export const ROTULO_PERFIL: Record<PerfilUsuario, string> = {
  ADMIN: 'Administrador',
  FUNCIONARIO: 'Funcionário',
}

const CONTAS_DEMO_PROTEGIDAS = new Set(['admin@karter.dev', 'funcionario@karter.dev'])

/** Indica se o e-mail pertence a uma das contas padrão bloqueadas no modo demonstração. */
export function isContaDemoProtegida(
  email: string | null | undefined,
  modoDemo = import.meta.env.VITE_DEMO_MODE === 'true',
): boolean {
  if (!modoDemo || !email) return false
  return CONTAS_DEMO_PROTEGIDAS.has(email.trim().toLowerCase())
}

/** Rota padrão exibida logo após o login ou ao acessar `/`. */
export function rotaInicialPorPerfil(perfil: PerfilUsuario): string {
  return perfil === 'ADMIN' ? '/painel' : '/locacoes'
}

function contemCaractereDeControle(texto: string): boolean {
  for (let i = 0; i < texto.length; i += 1) {
    const codigo = texto.charCodeAt(i)
    if (codigo <= 0x1f || codigo === 0x7f) return true
  }
  return false
}

let encerrandoSessao = false

/** Indica que logout ou expiração está navegando para `/login` para evitar redirect concorrente em `RotaProtegida`. */
export function isSessaoSendoEncerrada(): boolean {
  return encerrandoSessao
}

export function definirSessaoSendoEncerrada(ativo: boolean) {
  encerrandoSessao = ativo
}

/**
 * Valida o parâmetro `?voltar=` para evitar open redirect e loops em `/login` e `/cadastro`.
 * Aceita apenas caminhos relativos internos começando com `/` (e nunca `//` ou `\`).
 */
export function sanitizarDestinoVoltar(voltar: string | null | undefined): string | null {
  if (!voltar) return null
  if (!voltar.startsWith('/') || voltar.startsWith('//') || voltar.includes('\\')) return null
  if (contemCaractereDeControle(voltar)) return null

  try {
    const url = new URL(voltar, 'https://karter.local')
    if (url.origin !== 'https://karter.local') return null
    if (
      !url.pathname.startsWith('/') ||
      url.pathname === '/login' ||
      url.pathname.startsWith('/login/') ||
      url.pathname === '/cadastro' ||
      url.pathname.startsWith('/cadastro/')
    ) {
      return null
    }
    return `${url.pathname}${url.search}${url.hash}`
  } catch {
    return null
  }
}

/**
 * Limpa todos os dados em cache da sessão anterior.
 * Quando `renovarCsrf` é true (ex.: expiração 401), dispara `/auth/me` para garantir cookie `XSRF-TOKEN`.
 */
export function limparSessaoNoCache(queryClient: QueryClient, opcoes?: { renovarCsrf?: boolean }) {
  void queryClient.cancelQueries()
  queryClient.clear()
  queryClient.setQueryData<UsuarioLogado | null>(CHAVE_SESSAO, null)
  if (opcoes?.renovarCsrf) {
    void queryClient.invalidateQueries({ queryKey: CHAVE_SESSAO })
  }
}

/**
 * Consulta a sessão atual em `GET /auth/me`.
 * Resposta 401 significa "sem sessão" (`null`) e não é tratada como erro de tela.
 */
export function useSessao() {
  return useQuery({
    queryKey: CHAVE_SESSAO,
    queryFn: async ({ signal }) => {
      try {
        return await http<UsuarioLogado>('/auth/me', { signal, tempoLimiteMs: TEMPO_LIMITE_SESSAO_MS })
      } catch (erro) {
        if (erro instanceof ApiError && erro.status === 401) return null
        throw erro
      }
    },
    retry: deveTentarSessaoDeNovo,
    retryDelay: 5_000,
    staleTime: 60_000,
  })
}

export function useLogin() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (credenciais: { email: string; senha: string }) =>
      http<UsuarioLogado>('/auth/login', { method: 'POST', body: credenciais }),
    onSuccess: (usuario) => {
      queryClient.clear()
      queryClient.setQueryData(CHAVE_SESSAO, usuario)
    },
  })
}

export function useCadastro() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (dados: { nome: string; email: string; senha: string }) =>
      http<UsuarioLogado>('/auth/cadastro', { method: 'POST', body: dados }),
    onSuccess: (usuario) => {
      queryClient.clear()
      queryClient.setQueryData(CHAVE_SESSAO, usuario)
    },
  })
}

export function useLogout() {
  return useMutation({
    mutationFn: async () => {
      try {
        await http<void>('/auth/logout', { method: 'POST' })
      } catch (erro) {
        // Se a sessão já expirou no servidor, segue com a limpeza local do logout voluntário.
        if (erro instanceof ApiError && erro.status === 401) return
        throw erro
      }
    },
  })
}

export function useAlterarSenha() {
  return useMutation({
    mutationFn: (dados: { senhaAtual: string; novaSenha: string }) =>
      http<void>('/auth/senha', { method: 'PATCH', body: dados }),
  })
}
