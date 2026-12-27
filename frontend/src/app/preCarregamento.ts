import type { QueryClient } from '@tanstack/react-query'

import { consultaClientes } from '@/features/clientes/api'
import { consultaLancamentos, consultaResumoFinanceiro } from '@/features/financeiro/api'
import { consultaIndicadores } from '@/features/indicadores/api'
import { consultaLocacoes } from '@/features/locacoes/api'
import { consultaUsuarios } from '@/features/usuarios/api'
import {
  consultaDisponibilidadeFrota,
  consultaResumoDisponibilidade,
  consultaVeiculos,
} from '@/features/veiculos/api'
import { CHAVE_SESSAO } from '@/lib/sessao'

const LISTA_INICIAL = { busca: '', pagina: 0 }

/**
 * Consultas que cada página faz ao abrir, com os filtros iniciais dela.
 * Se o filtro inicial de uma página mudar, mude aqui também; senão o cache não é aproveitado.
 */
const CONSULTAS_POR_ROTA: Record<string, (queryClient: QueryClient) => Promise<unknown>> = {
  '/painel': (qc) => qc.prefetchQuery(consultaIndicadores({})),
  '/clientes': (qc) => qc.prefetchQuery(consultaClientes(LISTA_INICIAL)),
  '/veiculos': (qc) => qc.prefetchQuery(consultaVeiculos(LISTA_INICIAL)),
  '/disponibilidade': (qc) =>
    Promise.all([
      qc.prefetchQuery(consultaDisponibilidadeFrota(LISTA_INICIAL)),
      qc.prefetchQuery(consultaResumoDisponibilidade()),
    ]),
  '/locacoes': (qc) => qc.prefetchQuery(consultaLocacoes(LISTA_INICIAL)),
  '/financeiro': (qc) =>
    Promise.all([
      qc.prefetchQuery(consultaLancamentos({ pagina: 0 })),
      qc.prefetchQuery(consultaResumoFinanceiro({})),
    ]),
  '/usuarios': (qc) => qc.prefetchQuery(consultaUsuarios(LISTA_INICIAL)),
}

/** Busca os dados iniciais de uma página. Não repete o que ainda está recente no cache nem lança erro. */
export async function preCarregarRota(queryClient: QueryClient, rota: string) {
  await CONSULTAS_POR_ROTA[rota]?.(queryClient)
}

/** Pré-carrega uma página por vez, para não disputar o servidor com a tela aberta. */
export async function preCarregarRotas(queryClient: QueryClient, rotas: string[], sinal: AbortSignal) {
  for (const rota of rotas) {
    // `null` indica que a sessão acabou de ser encerrada (logout ou expiração).
    if (sinal.aborted || queryClient.getQueryData(CHAVE_SESSAO) === null) return
    await preCarregarRota(queryClient, rota)
  }
}
