import { CarIcon, KeyRoundIcon, TrendingUpIcon } from 'lucide-react'
import type { ReactNode } from 'react'

import { MarcaKarter } from '@/components/MarcaKarter'

const DESTAQUES = [
  {
    icone: CarIcon,
    titulo: 'Frota e disponibilidade',
    descricao: 'Acompanhe veículos disponíveis, alugados e em manutenção.',
  },
  {
    icone: KeyRoundIcon,
    titulo: 'Locações e devoluções',
    descricao: 'Registre retiradas, prazos e devoluções com cálculo automático.',
  },
  {
    icone: TrendingUpIcon,
    titulo: 'Financeiro e indicadores',
    descricao: 'Receitas, despesas e taxa de ocupação atualizados em tempo real.',
  },
]

interface Props {
  titulo: string
  subtitulo: string
  rodape?: ReactNode
  children: ReactNode
}

/**
 * Layout compartilhado pelas telas públicas de autenticação (`/login` e `/cadastro`):
 * duas colunas no desktop (painel escuro à esquerda e cartão à direita) e faixa compacta no celular.
 */
export function AuthLayout({ titulo, subtitulo, rodape, children }: Props) {
  return (
    <div className="flex min-h-svh flex-col bg-background lg:grid lg:grid-cols-2">
      <header className="flex items-center bg-header px-5 py-4 text-header-foreground lg:hidden">
        <MarcaKarter />
      </header>

      <aside className="relative hidden flex-col bg-header px-12 py-12 text-header-foreground lg:flex xl:px-16">
        <div className="lg:absolute lg:top-10 lg:left-12 xl:left-16">
          <MarcaKarter tamanho="lg" />
        </div>

        <div className="m-auto w-full max-w-md py-12">
          <div className="mb-6 h-1 w-12 rounded-full bg-header-accent" aria-hidden="true" />
          <h2 className="font-heading text-[2rem] leading-[1.15] font-bold tracking-[-0.03em]">
            Gestão completa da sua locadora em um só lugar
          </h2>
          <p className="mt-4 text-base leading-relaxed text-header-muted">
            Controle clientes, frota, locações e financeiro com rapidez e clareza no dia a dia da equipe.
          </p>

          <ul className="mt-10 flex flex-col gap-5">
            {DESTAQUES.map(({ icone: Icone, titulo: tituloItem, descricao }) => (
              <li key={tituloItem} className="flex items-start gap-3.5">
                <span className="mt-0.5 flex size-9 shrink-0 items-center justify-center rounded-lg bg-header-foreground/10 text-header-accent">
                  <Icone className="size-4" aria-hidden="true" />
                </span>
                <div>
                  <p className="font-semibold text-header-foreground">{tituloItem}</p>
                  <p className="mt-0.5 text-sm text-header-muted">{descricao}</p>
                </div>
              </li>
            ))}
          </ul>
        </div>
      </aside>

      <main className="flex flex-1 items-center justify-center px-5 py-10 sm:px-10">
        <div className="w-full max-w-[26rem] rounded-xl border bg-card p-7 shadow-sm sm:p-9">
          <div className="mb-7">
            <h1 className="font-heading text-[1.75rem] leading-tight font-bold tracking-[-0.03em]">{titulo}</h1>
            <p className="mt-1.5 text-muted-foreground">{subtitulo}</p>
          </div>

          {children}

          {rodape && <p className="mt-6 text-center text-sm text-muted-foreground">{rodape}</p>}
        </div>
      </main>
    </div>
  )
}
