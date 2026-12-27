import { keepPreviousData, queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { http } from '@/lib/http'
import { TAMANHO_PAGINA, type Pagina } from '@/lib/pagina'
import { CHAVE_SESSAO, type PerfilUsuario } from '@/lib/sessao'

export interface Usuario {
  id: number
  nome: string
  email: string
  perfil: PerfilUsuario
  ativo: boolean
  criadoEm: string
  atualizadoEm: string
}

export interface UsuarioCadastroRequest {
  nome: string
  email: string
  perfil: PerfilUsuario
  senha: string
}

export interface UsuarioAtualizacaoRequest {
  nome: string
  email: string
  perfil: PerfilUsuario
  ativo: boolean
}

interface FiltroUsuarios {
  busca: string
  pagina: number
}

const chaves = {
  todos: ['usuarios'] as const,
  lista: (filtro: FiltroUsuarios) => ['usuarios', 'lista', filtro] as const,
}

export function consultaUsuarios(filtro: FiltroUsuarios) {
  return queryOptions({
    queryKey: chaves.lista(filtro),
    queryFn: ({ signal }) =>
      http<Pagina<Usuario>>('/usuarios', {
        params: { busca: filtro.busca, pagina: filtro.pagina, tamanho: TAMANHO_PAGINA },
        signal,
      }),
    placeholderData: keepPreviousData,
  })
}

export function useUsuarios(filtro: FiltroUsuarios) {
  return useQuery(consultaUsuarios(filtro))
}

export function useCriarUsuario() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (dados: UsuarioCadastroRequest) => http<Usuario>('/usuarios', { method: 'POST', body: dados }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: chaves.todos }),
  })
}

export function useAtualizarUsuario() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, dados }: { id: number; dados: UsuarioAtualizacaoRequest }) =>
      http<Usuario>(`/usuarios/${id}`, { method: 'PUT', body: dados }),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todos }),
        queryClient.invalidateQueries({ queryKey: CHAVE_SESSAO }),
      ])
    },
  })
}

export function useRedefinirSenhaUsuario() {
  return useMutation({
    mutationFn: ({ id, novaSenha }: { id: number; novaSenha: string }) =>
      http<void>(`/usuarios/${id}/senha`, { method: 'PATCH', body: { novaSenha } }),
  })
}
