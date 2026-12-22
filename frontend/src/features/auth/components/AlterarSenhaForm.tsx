import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'

import { FormModalBody, FormModalFooter } from '@/components/FormModal'
import { PasswordInput } from '@/components/PasswordInput'
import { Field, FieldDescription, FieldError, FieldLabel } from '@/components/ui/field'
import { ApiError, mensagemDeErro } from '@/lib/http'

import { alterarSenhaSchema, type AlterarSenhaFormValues } from '../schema'

const VAZIO: AlterarSenhaFormValues = {
  senhaAtual: '',
  novaSenha: '',
  confirmacaoNovaSenha: '',
}

interface Props {
  /** Deve rejeitar com o erro da API para que o formulário o exiba. */
  onSubmit: (valores: { senhaAtual: string; novaSenha: string }) => Promise<unknown>
  onCancel: () => void
}

export function AlterarSenhaForm({ onSubmit, onCancel }: Props) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<AlterarSenhaFormValues>({
    resolver: zodResolver(alterarSenhaSchema),
    defaultValues: VAZIO,
  })

  const enviar = handleSubmit(async ({ senhaAtual, novaSenha }) => {
    try {
      await onSubmit({ senhaAtual, novaSenha })
    } catch (erro) {
      if (erro instanceof ApiError && erro.errosDeCampo.length > 0) {
        let aplicouCampo = false
        for (const { campo, mensagem } of erro.errosDeCampo) {
          if (campo in VAZIO) {
            setError(campo as keyof AlterarSenhaFormValues, { message: mensagem }, { shouldFocus: !aplicouCampo })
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

  return (
    <form onSubmit={enviar} noValidate className="flex min-h-0 flex-1 flex-col">
      <FormModalBody>
        <Field data-invalid={!!errors.senhaAtual}>
          <FieldLabel htmlFor="senhaAtual">Senha atual</FieldLabel>
          <PasswordInput
            id="senhaAtual"
            autoComplete="current-password"
            aria-invalid={!!errors.senhaAtual}
            {...register('senhaAtual')}
          />
          <FieldError errors={[errors.senhaAtual]} />
        </Field>

        <Field data-invalid={!!errors.novaSenha}>
          <FieldLabel htmlFor="novaSenha">Nova senha</FieldLabel>
          <PasswordInput
            id="novaSenha"
            autoComplete="new-password"
            aria-invalid={!!errors.novaSenha}
            {...register('novaSenha')}
          />
          <FieldDescription>Mínimo de 8 caracteres.</FieldDescription>
          <FieldError errors={[errors.novaSenha]} />
        </Field>

        <Field data-invalid={!!errors.confirmacaoNovaSenha}>
          <FieldLabel htmlFor="confirmacaoNovaSenha">Confirmar nova senha</FieldLabel>
          <PasswordInput
            id="confirmacaoNovaSenha"
            autoComplete="new-password"
            aria-invalid={!!errors.confirmacaoNovaSenha}
            {...register('confirmacaoNovaSenha')}
          />
          <FieldError errors={[errors.confirmacaoNovaSenha]} />
        </Field>

        {errors.root && (
          <p
            role="alert"
            className="rounded-lg border border-destructive/25 bg-destructive/10 px-3.5 py-2.5 text-sm font-medium text-destructive"
          >
            {errors.root.message}
          </p>
        )}
      </FormModalBody>

      <FormModalFooter rotuloEnviar="Alterar senha" enviando={isSubmitting} aoCancelar={onCancel} />
    </form>
  )
}
