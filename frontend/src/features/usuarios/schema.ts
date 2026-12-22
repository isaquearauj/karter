import { z } from 'zod'

const camposBase = {
  nome: z.string().trim().min(1, 'Informe o nome.').max(120, 'O nome deve ter no máximo 120 caracteres.'),
  email: z
    .string()
    .trim()
    .min(1, 'Informe o e-mail.')
    .max(160, 'O e-mail deve ter no máximo 160 caracteres.')
    .pipe(z.email('E-mail inválido.')),
  perfil: z.enum(['ADMIN', 'FUNCIONARIO'], { error: 'Selecione o perfil.' }),
}

/** Mesmas regras do UsuarioRequest do backend. */
export const usuarioCadastroSchema = z.object({
  ...camposBase,
  senha: z
    .string()
    .min(1, 'Informe a senha.')
    .min(8, 'A senha deve ter pelo menos 8 caracteres.')
    .max(72, 'A senha deve ter no máximo 72 caracteres.'),
})

export type UsuarioCadastroFormValues = z.infer<typeof usuarioCadastroSchema>

/** Mesmas regras do UsuarioAtualizacaoRequest do backend. */
export const usuarioEdicaoSchema = z.object({
  ...camposBase,
  situacao: z.enum(['ATIVO', 'INATIVO'], { error: 'Selecione a situação.' }),
})

export type UsuarioEdicaoFormValues = z.infer<typeof usuarioEdicaoSchema>

/** Mesmas regras do RedefinirSenhaRequest do backend. */
export const redefinirSenhaSchema = z
  .object({
    novaSenha: z
      .string()
      .min(1, 'Informe a nova senha.')
      .min(8, 'A nova senha deve ter pelo menos 8 caracteres.')
      .max(72, 'A nova senha deve ter no máximo 72 caracteres.'),
    confirmacaoNovaSenha: z.string().min(1, 'Confirme a nova senha.'),
  })
  .refine((dados) => dados.novaSenha === dados.confirmacaoNovaSenha, {
    path: ['confirmacaoNovaSenha'],
    message: 'As senhas não conferem.',
  })

export type RedefinirSenhaFormValues = z.infer<typeof redefinirSenhaSchema>
