import { zodResolver } from '@hookform/resolvers/zod'
import { EyeIcon, EyeOffIcon } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'

import { Button } from '@/components/ui/button'
import { Field, FieldError, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { ApiError, mensagemDeErro } from '@/lib/http'

import { loginSchema, type LoginFormValues } from '../schema'

const VAZIO: LoginFormValues = { email: '', senha: '' }
const ATRASO_AVISO_SERVIDOR_MS = 3_000
const MENSAGEM_INICIANDO_SERVIDOR =
  'Iniciando o servidor… no primeiro acesso isso pode levar até 50 segundos.'

const SENHA_DEMO = 'karter123'
const CONTAS_DEMO = [
  { perfil: 'Administrador', email: 'admin@karter.dev' },
  { perfil: 'Funcionário', email: 'funcionario@karter.dev' },
] as const

interface Props {
  /** Deve rejeitar com o erro da API para que o formulário o exiba. */
  onSubmit: (valores: LoginFormValues) => Promise<unknown>
  /** Quando verdadeiro, exibe o bloco de acesso rápido com credenciais de demonstração. */
  modoDemo?: boolean
}

export function LoginForm({ onSubmit, modoDemo = false }: Props) {
  const [mostrarSenha, setMostrarSenha] = useState(false)
  const [demorando, setDemorando] = useState(false)

  const {
    register,
    handleSubmit,
    setError,
    setValue,
    clearErrors,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: VAZIO,
  })

  useEffect(() => {
    if (!isSubmitting) {
      return
    }
    const timer = setTimeout(() => setDemorando(true), ATRASO_AVISO_SERVIDOR_MS)
    return () => {
      clearTimeout(timer)
      setDemorando(false)
    }
  }, [isSubmitting])

  const enviar = handleSubmit(async (valores) => {
    try {
      await onSubmit(valores)
    } catch (erro) {
      if (erro instanceof ApiError && erro.errosDeCampo.length > 0) {
        let aplicouCampo = false
        for (const { campo, mensagem } of erro.errosDeCampo) {
          if (campo in VAZIO) {
            setError(campo as keyof LoginFormValues, { message: mensagem }, { shouldFocus: !aplicouCampo })
            aplicouCampo = true
          }
        }
        if (!aplicouCampo) {
          setError('root', { message: mensagemDeErro(erro) })
        }
      } else {
        setError('root', { message: mensagemDeErro(erro) })
      }
    }
  })

  const entrarComoDemo = (email: string) => {
    clearErrors()
    setValue('email', email, { shouldValidate: false })
    setValue('senha', SENHA_DEMO, { shouldValidate: false })
    void enviar()
  }

  return (
    <>
      <form onSubmit={enviar} noValidate className="flex flex-col gap-5">
        <Field data-invalid={!!errors.email}>
          <FieldLabel htmlFor="email">E-mail</FieldLabel>
          <Input
            id="email"
            type="email"
            autoComplete="username"
            autoFocus
            placeholder="nome@karter.dev"
            aria-invalid={!!errors.email}
            {...register('email')}
          />
          <FieldError errors={[errors.email]} />
        </Field>

        <Field data-invalid={!!errors.senha}>
          <FieldLabel htmlFor="senha">Senha</FieldLabel>
          <div className="relative">
            <Input
              id="senha"
              type={mostrarSenha ? 'text' : 'password'}
              autoComplete="current-password"
              className="pr-11"
              aria-invalid={!!errors.senha}
              {...register('senha')}
            />
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              aria-label={mostrarSenha ? 'Ocultar senha' : 'Mostrar senha'}
              aria-pressed={mostrarSenha}
              className="absolute top-1/2 right-1 -translate-y-1/2 text-muted-foreground hover:text-foreground"
              onClick={() => setMostrarSenha((atual) => !atual)}
            >
              {mostrarSenha ? <EyeOffIcon /> : <EyeIcon />}
            </Button>
          </div>
          <FieldError errors={[errors.senha]} />
        </Field>

        {errors.root && (
          <p
            role="alert"
            className="rounded-lg border border-destructive/25 bg-destructive/10 px-3.5 py-2.5 font-medium text-destructive"
          >
            {errors.root.message}
          </p>
        )}

        <Button type="submit" className="mt-1 w-full" disabled={isSubmitting}>
          {isSubmitting ? 'Entrando…' : 'Entrar'}
        </Button>

        {demorando && (
          <p role="status" aria-live="polite" className="text-center text-xs text-muted-foreground">
            {MENSAGEM_INICIANDO_SERVIDOR}
          </p>
        )}
      </form>

      {modoDemo && (
        <section
          aria-label="Ambiente de demonstração"
          className="mt-6 rounded-lg border bg-muted p-4"
        >
          <p className="text-sm font-semibold text-foreground">Ambiente de demonstração</p>
          <p className="mt-1 text-xs text-muted-foreground">
            Os dados são restaurados diariamente. Senha:{' '}
            <code className="font-mono font-medium text-foreground">{SENHA_DEMO}</code>
          </p>

          <div className="mt-3 flex flex-col gap-2">
            {CONTAS_DEMO.map(({ perfil, email }) => (
              <Button
                key={email}
                type="button"
                variant="outline"
                disabled={isSubmitting}
                className="w-full justify-between px-3.5"
                onClick={() => entrarComoDemo(email)}
              >
                <span>{perfil}</span>
                <span className="truncate text-xs font-normal text-muted-foreground">{email}</span>
              </Button>
            ))}
          </div>
        </section>
      )}
    </>
  )
}
