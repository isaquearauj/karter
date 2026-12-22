import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router'

import { Toaster } from '@/components/ui/sonner'
import { registrarSessaoExpirada } from '@/lib/http'
import {
  definirSessaoSendoEncerrada,
  isSessaoSendoEncerrada,
  limparSessaoNoCache,
  MENSAGEM_SESSAO_EXPIRADA,
  sanitizarDestinoVoltar,
} from '@/lib/sessao'

import { router } from './app/router'
import './index.css'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: { staleTime: 30_000, retry: 1, refetchOnWindowFocus: false },
  },
})

registrarSessaoExpirada(() => {
  const { pathname, search, hash } = router.state.location
  if (pathname === '/login' || isSessaoSendoEncerrada()) return

  definirSessaoSendoEncerrada(true)
  limparSessaoNoCache(queryClient, { renovarCsrf: true })

  const rotaAtual = `${pathname}${search}${hash}`
  const voltar = pathname !== '/' ? sanitizarDestinoVoltar(rotaAtual) : null
  const destino = voltar ? `/login?voltar=${encodeURIComponent(voltar)}` : '/login'

  void Promise.resolve(
    router.navigate(destino, {
      replace: true,
      state: { avisoSessaoExpirada: MENSAGEM_SESSAO_EXPIRADA },
    }),
  ).finally(() => {
    definirSessaoSendoEncerrada(false)
  })
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
      <Toaster position="top-center" richColors />
    </QueryClientProvider>
  </StrictMode>,
)
