import { cn } from '@/lib/utils'

interface Props {
  ativo: boolean
}

export function SituacaoUsuarioBadge({ ativo }: Props) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold',
        ativo
          ? 'bg-status-available text-status-available-foreground'
          : 'bg-status-maintenance text-status-maintenance-foreground',
      )}
    >
      {ativo ? 'Ativo' : 'Inativo'}
    </span>
  )
}
