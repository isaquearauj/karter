import { EyeIcon, EyeOffIcon } from 'lucide-react'
import { type ComponentProps, useState } from 'react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { cn } from '@/lib/utils'

type Props = Omit<ComponentProps<typeof Input>, 'type'>

/** Campo de senha padrão do sistema com botão de mostrar/ocultar acessível. */
export function PasswordInput({ className, disabled, ...props }: Props) {
  const [visivel, setVisivel] = useState(false)

  return (
    <div className="relative">
      <Input
        type={visivel ? 'text' : 'password'}
        disabled={disabled}
        className={cn('pr-11', className)}
        {...props}
      />
      <Button
        type="button"
        variant="ghost"
        size="icon-sm"
        disabled={disabled}
        aria-label={visivel ? 'Ocultar senha' : 'Mostrar senha'}
        aria-pressed={visivel}
        className="absolute top-1/2 right-1 -translate-y-1/2 text-muted-foreground hover:text-foreground"
        onClick={() => setVisivel((atual) => !atual)}
      >
        {visivel ? <EyeOffIcon /> : <EyeIcon />}
      </Button>
    </div>
  )
}
