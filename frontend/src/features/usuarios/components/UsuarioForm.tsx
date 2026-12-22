import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm, type UseFormSetError } from 'react-hook-form'

import { FormModalBody, FormModalFooter, FormModalRow } from '@/components/FormModal'
import { PasswordInput } from '@/components/PasswordInput'
import { Select, type OpcaoSelect } from '@/components/Select'
import { Field, FieldDescription, FieldError, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { ApiError, mensagemDeErro } from '@/lib/http'
import { ROTULO_PERFIL, type PerfilUsuario } from '@/lib/sessao'

import type { UsuarioAtualizacaoRequest, UsuarioCadastroRequest } from '../api'
import {
  usuarioCadastroSchema,
  usuarioEdicaoSchema,
  type UsuarioCadastroFormValues,
  type UsuarioEdicaoFormValues,
} from '../schema'

const PERFIS: OpcaoSelect<PerfilUsuario>[] = [
  { valor: 'FUNCIONARIO', rotulo: ROTULO_PERFIL.FUNCIONARIO },
  { valor: 'ADMIN', rotulo: ROTULO_PERFIL.ADMIN },
]

const SITUACOES: OpcaoSelect<'ATIVO' | 'INATIVO'>[] = [
  { valor: 'ATIVO', rotulo: 'Ativo' },
  { valor: 'INATIVO', rotulo: 'Inativo' },
]

function tratarErroApi<T extends Record<string, unknown>>(
  erro: unknown,
  camposValidos: readonly (keyof T)[],
  setError: UseFormSetError<T>,
) {
  if (erro instanceof ApiError && erro.errosDeCampo.length > 0) {
    let aplicouCampo = false
    for (const { campo, mensagem } of erro.errosDeCampo) {
      if (camposValidos.includes(campo as keyof T)) {
        setError(campo as never, { message: mensagem }, { shouldFocus: !aplicouCampo })
        aplicouCampo = true
      }
    }
    if (!aplicouCampo) {
      setError('root', { message: mensagemDeErro(erro) })
    }
  } else if (erro instanceof ApiError && erro.status === 409) {
    if (erro.message.toLowerCase().includes('e-mail')) {
      setError('email' as never, { message: erro.message }, { shouldFocus: true })
    } else {
      setError('root', { message: erro.message })
    }
  } else {
    setError('root', { message: mensagemDeErro(erro) })
  }
}

interface CadastroProps {
  modo: 'cadastro'
  rotuloEnviar: string
  /** Deve rejeitar com o erro da API para que o formulário o exiba. */
  onSubmit: (valores: UsuarioCadastroRequest) => Promise<unknown>
  onCancel: () => void
}

interface EdicaoProps {
  modo: 'edicao'
  valoresIniciais: UsuarioAtualizacaoRequest
  rotuloEnviar: string
  /** Deve rejeitar com o erro da API para que o formulário o exiba. */
  onSubmit: (valores: UsuarioAtualizacaoRequest) => Promise<unknown>
  onCancel: () => void
}

export type UsuarioFormProps = CadastroProps | EdicaoProps

const CAMPOS_CADASTRO = ['nome', 'email', 'perfil', 'senha'] as const
const CAMPOS_EDICAO = ['nome', 'email', 'perfil', 'situacao'] as const

function UsuarioCadastroForm({ rotuloEnviar, onSubmit, onCancel }: Omit<CadastroProps, 'modo'>) {
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<UsuarioCadastroFormValues>({
    resolver: zodResolver(usuarioCadastroSchema),
    defaultValues: { nome: '', email: '', perfil: 'FUNCIONARIO', senha: '' },
  })

  const enviar = handleSubmit(async (valores) => {
    try {
      await onSubmit(valores)
    } catch (erro) {
      tratarErroApi(erro, CAMPOS_CADASTRO, setError)
    }
  })

  return (
    <form onSubmit={enviar} noValidate className="flex min-h-0 flex-1 flex-col">
      <FormModalBody>
        <Field data-invalid={!!errors.nome}>
          <FieldLabel htmlFor="nome">Nome completo</FieldLabel>
          <Input id="nome" autoComplete="off" aria-invalid={!!errors.nome} {...register('nome')} />
          <FieldError errors={[errors.nome]} />
        </Field>

        <Field data-invalid={!!errors.email}>
          <FieldLabel htmlFor="email">E-mail</FieldLabel>
          <Input id="email" type="email" autoComplete="off" aria-invalid={!!errors.email} {...register('email')} />
          <FieldError errors={[errors.email]} />
        </Field>

        <Field data-invalid={!!errors.perfil}>
          <FieldLabel htmlFor="perfil">Perfil</FieldLabel>
          <Controller
            control={control}
            name="perfil"
            render={({ field }) => (
              <Select
                id="perfil"
                opcoes={PERFIS}
                valor={field.value}
                aoMudar={field.onChange}
                invalido={!!errors.perfil}
              />
            )}
          />
          <FieldError errors={[errors.perfil]} />
        </Field>

        <Field data-invalid={!!errors.senha}>
          <FieldLabel htmlFor="senha">Senha</FieldLabel>
          <PasswordInput id="senha" autoComplete="new-password" aria-invalid={!!errors.senha} {...register('senha')} />
          <FieldDescription>Mínimo de 8 caracteres.</FieldDescription>
          <FieldError errors={[errors.senha]} />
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

      <FormModalFooter rotuloEnviar={rotuloEnviar} enviando={isSubmitting} aoCancelar={onCancel} />
    </form>
  )
}

function UsuarioEdicaoForm({ valoresIniciais, rotuloEnviar, onSubmit, onCancel }: Omit<EdicaoProps, 'modo'>) {
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<UsuarioEdicaoFormValues>({
    resolver: zodResolver(usuarioEdicaoSchema),
    defaultValues: {
      nome: valoresIniciais.nome,
      email: valoresIniciais.email,
      perfil: valoresIniciais.perfil,
      situacao: valoresIniciais.ativo ? 'ATIVO' : 'INATIVO',
    },
  })

  const enviar = handleSubmit(async ({ nome, email, perfil, situacao }) => {
    try {
      await onSubmit({ nome, email, perfil, ativo: situacao === 'ATIVO' })
    } catch (erro) {
      tratarErroApi(erro, CAMPOS_EDICAO, setError)
    }
  })

  return (
    <form onSubmit={enviar} noValidate className="flex min-h-0 flex-1 flex-col">
      <FormModalBody>
        <Field data-invalid={!!errors.nome}>
          <FieldLabel htmlFor="nome">Nome completo</FieldLabel>
          <Input id="nome" autoComplete="off" aria-invalid={!!errors.nome} {...register('nome')} />
          <FieldError errors={[errors.nome]} />
        </Field>

        <Field data-invalid={!!errors.email}>
          <FieldLabel htmlFor="email">E-mail</FieldLabel>
          <Input id="email" type="email" autoComplete="off" aria-invalid={!!errors.email} {...register('email')} />
          <FieldError errors={[errors.email]} />
        </Field>

        <FormModalRow>
          <Field data-invalid={!!errors.perfil}>
            <FieldLabel htmlFor="perfil">Perfil</FieldLabel>
            <Controller
              control={control}
              name="perfil"
              render={({ field }) => (
                <Select
                  id="perfil"
                  opcoes={PERFIS}
                  valor={field.value}
                  aoMudar={field.onChange}
                  invalido={!!errors.perfil}
                />
              )}
            />
            <FieldError errors={[errors.perfil]} />
          </Field>

          <Field data-invalid={!!errors.situacao}>
            <FieldLabel htmlFor="situacao">Situação</FieldLabel>
            <Controller
              control={control}
              name="situacao"
              render={({ field }) => (
                <Select
                  id="situacao"
                  opcoes={SITUACOES}
                  valor={field.value}
                  aoMudar={field.onChange}
                  invalido={!!errors.situacao}
                />
              )}
            />
            <FieldError errors={[errors.situacao]} />
          </Field>
        </FormModalRow>

        {errors.root && (
          <p
            role="alert"
            className="rounded-lg border border-destructive/25 bg-destructive/10 px-3.5 py-2.5 text-sm font-medium text-destructive"
          >
            {errors.root.message}
          </p>
        )}
      </FormModalBody>

      <FormModalFooter rotuloEnviar={rotuloEnviar} enviando={isSubmitting} aoCancelar={onCancel} />
    </form>
  )
}

export function UsuarioForm(props: UsuarioFormProps) {
  if (props.modo === 'cadastro') {
    return (
      <UsuarioCadastroForm
        rotuloEnviar={props.rotuloEnviar}
        onSubmit={props.onSubmit}
        onCancel={props.onCancel}
      />
    )
  }

  return (
    <UsuarioEdicaoForm
      valoresIniciais={props.valoresIniciais}
      rotuloEnviar={props.rotuloEnviar}
      onSubmit={props.onSubmit}
      onCancel={props.onCancel}
    />
  )
}
