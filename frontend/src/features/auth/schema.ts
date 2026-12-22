import { z } from 'zod'

/** Mesmas regras do LoginRequest do backend. */
export const loginSchema = z.object({
  email: z
    .string()
    .trim()
    .min(1, 'Informe o e-mail.')
    .max(160, 'O e-mail deve ter no máximo 160 caracteres.')
    .pipe(z.email('E-mail inválido.')),
  senha: z
    .string()
    .min(1, 'Informe a senha.')
    .max(72, 'A senha deve ter no máximo 72 caracteres.'),
})

export type LoginFormValues = z.infer<typeof loginSchema>

/** Mesmas regras do AlterarSenhaRequest do backend (senha entre 8 e 72 caracteres). */
export const alterarSenhaSchema = z
  .object({
    senhaAtual: z
      .string()
      .min(1, 'Informe a senha atual.')
      .max(72, 'A senha deve ter no máximo 72 caracteres.'),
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

export type AlterarSenhaFormValues = z.infer<typeof alterarSenhaSchema>
