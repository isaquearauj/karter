import { useId } from 'react'

import { cn } from '@/lib/utils'

interface IconeProps {
  className?: string
}

/** Símbolo geométrico da marca Karter. Usa `useId` para evitar colisão de máscaras SVG. */
export function IconeKarter({ className }: IconeProps) {
  const maskId = useId()

  return (
    <svg viewBox="0 0 64 64" fill="none" aria-hidden="true" className={className}>
      <defs>
        <mask id={maskId}>
          <rect width="64" height="64" fill="white" />
          <line x1="38.4" y1="33.9" x2="41.1" y2="37.8" stroke="black" strokeWidth="2.5" strokeLinecap="round" />
          <line x1="42.7" y1="40.1" x2="45.1" y2="43.6" stroke="black" strokeWidth="2.5" strokeLinecap="round" />
          <circle cx="46.9" cy="46.2" r="1.4" fill="black" />
        </mask>
      </defs>
      <line x1="13.5" y1="24" x2="17.5" y2="24" stroke="currentColor" strokeWidth="3.8" strokeLinecap="round" opacity="0.55" />
      <line x1="9.5" y1="32" x2="17.5" y2="32" stroke="currentColor" strokeWidth="3.8" strokeLinecap="round" opacity="0.88" />
      <line x1="14" y1="40" x2="17.5" y2="40" stroke="currentColor" strokeWidth="3.8" strokeLinecap="round" opacity="0.55" />
      <line x1="27" y1="15.5" x2="27" y2="48.5" stroke="currentColor" strokeWidth="9" strokeLinecap="round" />
      <line x1="27" y1="35" x2="47.5" y2="16.5" stroke="currentColor" strokeWidth="9" strokeLinecap="round" />
      <line
        x1="35"
        y1="29"
        x2="48.5"
        y2="48.5"
        stroke="currentColor"
        strokeWidth="9.5"
        strokeLinecap="round"
        mask={`url(#${maskId})`}
      />
    </svg>
  )
}

interface MarcaProps {
  /** Tamanho da marca: padrão na barra superior; `lg` na tela de login. */
  tamanho?: 'md' | 'lg'
  className?: string
}

/** Marca completa Karter (símbolo em laranja + nome em Sora). */
export function MarcaKarter({ tamanho = 'md', className }: MarcaProps) {
  return (
    <div className={cn('inline-flex items-center gap-2.5', className)}>
      <span
        className={cn(
          'flex shrink-0 items-center justify-center bg-primary text-primary-foreground',
          tamanho === 'lg' ? 'size-10 rounded-xl' : 'size-[2.125rem] rounded-[0.625rem]',
        )}
      >
        <IconeKarter className="size-full" />
      </span>
      <span
        className={cn(
          'font-heading font-bold tracking-[-0.01em]',
          tamanho === 'lg' ? 'text-xl' : 'text-[1.0625rem]',
        )}
      >
        Karter
      </span>
    </div>
  )
}
