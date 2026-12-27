import { expect, it } from 'vitest'

import { criarQueryClient } from './queryClient'

it('descarta pré-carregamento em andamento quando uma gravação termina', async () => {
  const queryClient = criarQueryClient()
  let responder = (_valor: string) => {}
  const preCarga = queryClient.prefetchQuery({
    queryKey: ['veiculos'],
    queryFn: ({ signal: _signal }) => new Promise<string>((resolve) => (responder = resolve)),
  })

  await queryClient.getMutationCache().build(queryClient, { mutationFn: async () => 'ok' }).execute(undefined)
  responder('antigo')
  await preCarga

  expect(queryClient.getQueryData(['veiculos'])).toBeUndefined()
})
