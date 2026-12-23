import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'

import { PasswordInput } from '@/components/PasswordInput'
import { Button } from '@/components/ui/button'
import { Field, FieldDescription, FieldError, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { ApiError, mensagemDeErro } from '@/lib/http'

import { cadastroSchema, type CadastroFormValues } from '../schema'

const VAZIO: CadastroFormValues = { nome: '', email: '', senha: '', confirmacaoSenha: '' }
const ATRASO_AVISO_SERVIDOR_MS = 3_000
const MENSAGEM_INICIANDO_SERVIDOR =
  'Iniciando o servidor… no primeiro acesso isso pode levar até 50 segundos.'

interface Props {
  /** Deve rejeitar com o erro da API para que o formulário o exiba. */
  onSubmit: (valores: { nome: string; email: string; senha: string }) => Promise<unknown>
}

export function CadastroForm({ onSubmit }: Props) {
  const [demorando, setDemorando] = useState(false)

  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<CadastroFormValues>({
    resolver: zodResolver(cadastroSchema),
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

  const enviar = handleSubmit(async ({ nome, email, senha }) => {
    try {
      await onSubmit({ nome, email, senha })
    } catch (erro) {
      if (erro instanceof ApiError && erro.errosDeCampo.length > 0) {
        let aplicouCampo = false
        for (const { campo, mensagem } of erro.errosDeCampo) {
          if (campo in VAZIO) {
            setError(campo as keyof CadastroFormValues, { message: mensagem }, { shouldFocus: !aplicouCampo })
            aplicouCampo = true
          }
        }
        if (!aplicouCampo) {
          setError('root', { message: mensagemDeErro(erro) })
        }
      } else if (erro instanceof ApiError && erro.status === 409) {
        setError('email', { message: erro.message }, { shouldFocus: true })
      } else {
        setError('root', { message: mensagemDeErro(erro) })
      }
    }
  })

  return (
    <form onSubmit={enviar} noValidate className="flex flex-col gap-5">
      <Field data-invalid={!!errors.nome}>
        <FieldLabel htmlFor="nome">Nome completo</FieldLabel>
        <Input
          id="nome"
          autoComplete="name"
          autoFocus
          placeholder="Seu nome"
          aria-invalid={!!errors.nome}
          {...register('nome')}
        />
        <FieldError errors={[errors.nome]} />
      </Field>

      <Field data-invalid={!!errors.email}>
        <FieldLabel htmlFor="email">E-mail</FieldLabel>
        <Input
          id="email"
          type="email"
          autoComplete="email"
          placeholder="nome@karter.dev"
          aria-invalid={!!errors.email}
          {...register('email')}
        />
        <FieldError errors={[errors.email]} />
      </Field>

      <Field data-invalid={!!errors.senha}>
        <FieldLabel htmlFor="senha">Senha</FieldLabel>
        <PasswordInput
          id="senha"
          autoComplete="new-password"
          aria-invalid={!!errors.senha}
          {...register('senha')}
        />
        <FieldDescription>Mínimo de 8 caracteres.</FieldDescription>
        <FieldError errors={[errors.senha]} />
      </Field>

      <Field data-invalid={!!errors.confirmacaoSenha}>
        <FieldLabel htmlFor="confirmacaoSenha">Confirmar senha</FieldLabel>
        <PasswordInput
          id="confirmacaoSenha"
          autoComplete="new-password"
          aria-invalid={!!errors.confirmacaoSenha}
          {...register('confirmacaoSenha')}
        />
        <FieldError errors={[errors.confirmacaoSenha]} />
      </Field>

      {errors.root && (
        <p
          role="alert"
          className="rounded-lg border border-destructive/25 bg-destructive/10 px-3.5 py-2.5 text-sm font-medium text-destructive"
        >
          {errors.root.message}
        </p>
      )}

      <Button type="submit" className="mt-1 w-full" disabled={isSubmitting}>
        {isSubmitting ? 'Criando conta…' : 'Criar conta'}
      </Button>

      {demorando && (
        <p role="status" aria-live="polite" className="text-center text-xs text-muted-foreground">
          {MENSAGEM_INICIANDO_SERVIDOR}
        </p>
      )}
    </form>
  )
}
