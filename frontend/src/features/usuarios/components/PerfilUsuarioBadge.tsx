import { ROTULO_PERFIL, type PerfilUsuario } from '@/lib/sessao'
import { cn } from '@/lib/utils'

const ESTILOS_PERFIL: Record<PerfilUsuario, string> = {
  ADMIN: 'bg-accent text-accent-foreground',
  FUNCIONARIO: 'bg-muted text-foreground',
}

interface Props {
  perfil: PerfilUsuario
}

export function PerfilUsuarioBadge({ perfil }: Props) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold',
        ESTILOS_PERFIL[perfil],
      )}
    >
      {ROTULO_PERFIL[perfil]}
    </span>
  )
}
