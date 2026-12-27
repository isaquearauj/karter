import { keepPreviousData, queryOptions, useQuery } from '@tanstack/react-query'

import { http } from '@/lib/http'

export interface FrotaIndicadores {
  total: number
  disponiveis: number
  alugados: number
  emManutencao: number
  taxaOcupacao: number
}

export interface LocacoesIndicadores {
  abertas: number
  atrasadas: number
  finalizadasNoPeriodo: number
  registradasNoPeriodo: number
}

export interface FinanceiroIndicadores {
  receitas: number
  despesas: number
  saldo: number
}

export interface SerieMensalItem {
  mes: string
  receitas: number
  despesas: number
}

export interface Indicadores {
  dataInicio: string | null
  dataFim: string | null
  frota: FrotaIndicadores
  locacoes: LocacoesIndicadores
  financeiro: FinanceiroIndicadores
  receitasDespesasMensais: SerieMensalItem[]
}

export interface FiltroIndicadores {
  dataInicio?: string
  dataFim?: string
}

const chaves = {
  todos: ['indicadores'] as const,
  consulta: (filtro: FiltroIndicadores) => ['indicadores', filtro] as const,
}

export function consultaIndicadores(filtro: FiltroIndicadores) {
  return queryOptions({
    queryKey: chaves.consulta(filtro),
    queryFn: ({ signal }) =>
      http<Indicadores>('/indicadores', {
        params: {
          dataInicio: filtro.dataInicio || undefined,
          dataFim: filtro.dataFim || undefined,
        },
        signal,
      }),
    placeholderData: keepPreviousData,
  })
}

export function useIndicadores(filtro: FiltroIndicadores, habilitado = true) {
  return useQuery({ ...consultaIndicadores(filtro), enabled: habilitado })
}
