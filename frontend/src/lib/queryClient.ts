import { MutationCache, QueryClient } from '@tanstack/react-query'

export function criarQueryClient() {
  const queryClient: QueryClient = new QueryClient({
    defaultOptions: {
      queries: { staleTime: 30_000, retry: 1, refetchOnWindowFocus: false },
    },
    mutationCache: new MutationCache({
      // Um pré-carregamento iniciado antes da gravação traria dados antigos marcados como recentes.
      // Cancelado, a página busca de novo ao abrir. Roda antes do `onSuccess` de cada hook.
      onSuccess: () => queryClient.cancelQueries({ type: 'inactive', fetchStatus: 'fetching' }),
    }),
  })
  return queryClient
}
