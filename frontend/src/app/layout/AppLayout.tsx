import { useQueryClient } from '@tanstack/react-query'
import { ChevronDownIcon, KeyRoundIcon, LogOutIcon, UserIcon } from 'lucide-react'
import { lazy, Suspense, useEffect, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router'
import { toast } from 'sonner'

import { MarcaKarter } from '@/components/MarcaKarter'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { mensagemDeErro } from '@/lib/http'
import {
  definirSessaoSendoEncerrada,
  limparSessaoNoCache,
  ROTULO_PERFIL,
  useLogout,
  useSessao,
} from '@/lib/sessao'
import { cn } from '@/lib/utils'

import { preCarregarRota, preCarregarRotas } from '../preCarregamento'

const AlterarSenhaModal = lazy(() => import('@/features/auth/components/AlterarSenhaModal'))

interface ItemMenu {
  rotulo: string
  para: string
  somenteAdmin?: boolean
}

/** Cada novo módulo entra no menu adicionando um item aqui. */
const MENU: ItemMenu[] = [
  { rotulo: 'Painel', para: '/painel', somenteAdmin: true },
  { rotulo: 'Clientes', para: '/clientes' },
  { rotulo: 'Veículos', para: '/veiculos' },
  { rotulo: 'Disponibilidade', para: '/disponibilidade' },
  { rotulo: 'Locações', para: '/locacoes' },
  { rotulo: 'Financeiro', para: '/financeiro', somenteAdmin: true },
  { rotulo: 'Usuários', para: '/usuarios', somenteAdmin: true },
]

interface ModalSenha {
  sessao: number
  aberto: boolean
}

export function AppLayout() {
  const { data: usuario } = useSessao()
  const logout = useLogout()
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const [modalSenha, setModalSenha] = useState<ModalSenha | null>(null)

  const perfil = usuario?.perfil
  useEffect(() => {
    if (!perfil) return
    const controle = new AbortController()
    const rotas = MENU.filter((item) => !item.somenteAdmin || perfil === 'ADMIN').map((item) => item.para)
    // A página aberta vem primeiro: as demais só começam depois que ela terminar de carregar.
    const aberta = window.location.pathname
    rotas.sort((a, b) => Number(b === aberta) - Number(a === aberta))
    void preCarregarRotas(queryClient, rotas, controle.signal)
    return () => controle.abort()
  }, [queryClient, perfil])

  const itensVisiveis = MENU.filter((item) => !item.somenteAdmin || usuario?.perfil === 'ADMIN')

  function abrirModalSenha() {
    setModalSenha((atual) => ({ sessao: (atual?.sessao ?? 0) + 1, aberto: true }))
  }

  function sair() {
    logout.mutate(undefined, {
      onSuccess: () => {
        definirSessaoSendoEncerrada(true)
        limparSessaoNoCache(queryClient)
        void Promise.resolve(navigate('/login', { replace: true })).finally(() => {
          definirSessaoSendoEncerrada(false)
        })
      },
      onError: (erro) => {
        toast.error(mensagemDeErro(erro))
      },
    })
  }

  return (
    <div className="flex h-svh flex-col">
      <header className="bg-header text-header-foreground">
        <div className="flex flex-wrap items-center gap-x-8 px-4 sm:px-10">
          <div className="flex min-h-14 items-center lg:min-h-16">
            <MarcaKarter />
          </div>

          {usuario && (
            <div className="order-2 ml-auto flex min-h-14 items-center lg:order-3 lg:min-h-16">
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <button
                    type="button"
                    aria-label={`Menu do usuário ${usuario.nome}`}
                    className="inline-flex h-10 max-w-full items-center gap-2 rounded-lg px-2.5 text-sm font-medium text-header-foreground transition-colors hover:bg-header-foreground/10 focus-visible:outline-2 focus-visible:outline-ring"
                  >
                    <UserIcon className="size-4 shrink-0 text-header-muted" aria-hidden="true" />
                    <span className="max-w-32 truncate sm:max-w-44">{usuario.nome}</span>
                    <ChevronDownIcon className="size-4 shrink-0 text-header-muted" aria-hidden="true" />
                  </button>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end" className="w-56">
                  <DropdownMenuLabel className="flex flex-col gap-0.5 px-2 py-1.5">
                    <span className="truncate text-sm font-semibold text-foreground">{usuario.nome}</span>
                    <span className="text-xs font-normal text-muted-foreground">
                      {ROTULO_PERFIL[usuario.perfil]}
                    </span>
                  </DropdownMenuLabel>
                  <DropdownMenuSeparator />
                  <DropdownMenuItem onSelect={abrirModalSenha}>
                    <KeyRoundIcon /> Alterar senha
                  </DropdownMenuItem>
                  <DropdownMenuItem disabled={logout.isPending} onSelect={sair}>
                    <LogOutIcon /> Sair
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            </div>
          )}

          <nav
            aria-label="Menu principal"
            className="order-3 flex w-full flex-wrap gap-1 border-t border-header-foreground/10 lg:order-2 lg:w-auto lg:border-t-0"
          >
            {itensVisiveis.map(({ rotulo, para }) => (
              <NavLink
                key={para}
                to={para}
                onPointerEnter={() => void preCarregarRota(queryClient, para)}
                onFocus={() => void preCarregarRota(queryClient, para)}
                className={({ isActive }) =>
                  cn(
                    'flex min-h-11 items-center border-y-[3px] border-transparent px-3 font-medium text-header-muted transition-colors hover:text-header-foreground lg:min-h-16 lg:px-3.5',
                    isActive && 'border-b-header-accent font-semibold text-header-foreground',
                  )
                }
              >
                {rotulo}
              </NavLink>
            ))}
          </nav>
        </div>
      </header>

      {/* A página nunca rola: quem rola é a área da tabela (DataTable). */}
      <main className="min-h-0 flex-1 overflow-y-auto px-4 py-6 sm:px-10 sm:py-8">
        <div className="mx-auto flex h-full max-w-[70rem] flex-col gap-6">
          <Outlet />
        </div>
      </main>

      {modalSenha && (
        <Suspense fallback={null}>
          <AlterarSenhaModal
            key={modalSenha.sessao}
            aberto={modalSenha.aberto}
            aoFechar={() => setModalSenha((atual) => atual && { ...atual, aberto: false })}
          />
        </Suspense>
      )}
    </div>
  )
}
