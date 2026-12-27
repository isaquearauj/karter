import { keepPreviousData, queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { http } from '@/lib/http'
import { TAMANHO_PAGINA, type Pagina } from '@/lib/pagina'

import type { LancamentoFormValues } from './schema'
import { converterValorMonetario } from './formatters'

export type TipoLancamento = 'RECEITA' | 'DESPESA'

export type CategoriaLancamento =
  | 'LOCACAO'
  | 'MULTA'
  | 'OUTRAS_RECEITAS'
  | 'MANUTENCAO'
  | 'SEGURO'
  | 'COMBUSTIVEL'
  | 'LIMPEZA'
  | 'IMPOSTO'
  | 'OUTRAS_DESPESAS'

export interface Lancamento {
  id: number
  tipo: TipoLancamento
  categoria: CategoriaLancamento
  descricao: string
  valor: number
  data: string
  locacaoId: number | null
  automatico: boolean
  criadoEm: string
  atualizadoEm: string
}

export interface ResumoFinanceiro {
  totalReceitas: number
  totalDespesas: number
  saldo: number
}

export interface FiltroLancamentos {
  tipo?: TipoLancamento
  dataInicio?: string
  dataFim?: string
  pagina: number
}

export interface FiltroResumoFinanceiro {
  tipo?: TipoLancamento
  dataInicio?: string
  dataFim?: string
}

const chaves = {
  todos: ['lancamentos'] as const,
  lista: (filtro: FiltroLancamentos) => ['lancamentos', 'lista', filtro] as const,
  resumo: (filtro: FiltroResumoFinanceiro) => ['lancamentos', 'resumo', filtro] as const,
}

export function consultaLancamentos(filtro: FiltroLancamentos) {
  return queryOptions({
    queryKey: chaves.lista(filtro),
    queryFn: ({ signal }) =>
      http<Pagina<Lancamento>>('/lancamentos', {
        params: {
          tipo: filtro.tipo,
          dataInicio: filtro.dataInicio || undefined,
          dataFim: filtro.dataFim || undefined,
          pagina: filtro.pagina,
          tamanho: TAMANHO_PAGINA,
        },
        signal,
      }),
    placeholderData: keepPreviousData,
  })
}

export function useLancamentos(filtro: FiltroLancamentos, habilitado = true) {
  return useQuery({ ...consultaLancamentos(filtro), enabled: habilitado })
}

export function consultaResumoFinanceiro(filtro: FiltroResumoFinanceiro) {
  return queryOptions({
    queryKey: chaves.resumo(filtro),
    queryFn: ({ signal }) =>
      http<ResumoFinanceiro>('/lancamentos/resumo', {
        params: {
          tipo: filtro.tipo,
          dataInicio: filtro.dataInicio || undefined,
          dataFim: filtro.dataFim || undefined,
        },
        signal,
      }),
    placeholderData: keepPreviousData,
  })
}

export function useResumoFinanceiro(filtro: FiltroResumoFinanceiro, habilitado = true) {
  return useQuery({ ...consultaResumoFinanceiro(filtro), enabled: habilitado })
}

export function useRegistrarLancamento() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (valores: LancamentoFormValues) =>
      http<Lancamento>('/lancamentos', {
        method: 'POST',
        body: {
          tipo: valores.tipo,
          categoria: valores.categoria,
          descricao: valores.descricao.trim(),
          valor: converterValorMonetario(valores.valor),
          data: valores.data,
        },
      }),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todos }),
        queryClient.invalidateQueries({ queryKey: ['indicadores'] }),
      ])
    },
  })
}

export function useExcluirLancamento() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => http<void>(`/lancamentos/${id}`, { method: 'DELETE' }),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todos }),
        queryClient.invalidateQueries({ queryKey: ['indicadores'] }),
      ])
    },
  })
}
