import { keepPreviousData, queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { apenasDigitos } from '@/lib/formatters'
import { http } from '@/lib/http'
import { TAMANHO_PAGINA, type Pagina } from '@/lib/pagina'

import type { ClienteFormValues } from './schema'

export interface Cliente {
  id: number
  nome: string
  cpf: string
  email: string
  telefone: string
  criadoEm: string
  atualizadoEm: string
}

interface FiltroClientes {
  busca: string
  pagina: number
}

const chaves = {
  todos: ['clientes'] as const,
  lista: (filtro: FiltroClientes) => ['clientes', 'lista', filtro] as const,
}

function paraRequest(valores: ClienteFormValues) {
  return { ...valores, cpf: apenasDigitos(valores.cpf), telefone: apenasDigitos(valores.telefone) }
}

export function consultaClientes(filtro: FiltroClientes) {
  return queryOptions({
    queryKey: chaves.lista(filtro),
    queryFn: ({ signal }) =>
      http<Pagina<Cliente>>('/clientes', { params: { busca: filtro.busca, pagina: filtro.pagina, tamanho: TAMANHO_PAGINA }, signal }),
    placeholderData: keepPreviousData,
  })
}

export function useClientes(filtro: FiltroClientes) {
  return useQuery(consultaClientes(filtro))
}

/** Cadastra (sem `id`) ou atualiza (com `id`) um cliente. */
export function useSalvarCliente() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, valores }: { id?: number; valores: ClienteFormValues }) =>
      id === undefined
        ? http<Cliente>('/clientes', { method: 'POST', body: paraRequest(valores) })
        : http<Cliente>(`/clientes/${id}`, { method: 'PUT', body: paraRequest(valores) }),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todos }),
        queryClient.invalidateQueries({ queryKey: ['locacoes'] }),
      ])
    },
  })
}

export function useExcluirCliente() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => http<void>(`/clientes/${id}`, { method: 'DELETE' }),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todos }),
        queryClient.invalidateQueries({ queryKey: ['locacoes'] }),
      ])
    },
  })
}
