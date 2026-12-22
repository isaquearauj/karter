import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

import { ApiError } from '@/lib/http'

import { AlterarSenhaForm } from './AlterarSenhaForm'

function renderizar(onSubmit = vi.fn().mockResolvedValue(undefined)) {
  render(<AlterarSenhaForm onSubmit={onSubmit} onCancel={vi.fn()} />)
  return onSubmit
}

describe('AlterarSenhaForm', () => {
  it('valida senha mínima e confirmação divergente', async () => {
    const onSubmit = renderizar()
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Senha atual'), 'karter123')
    await usuario.type(screen.getByLabelText('Nova senha'), 'curta')
    await usuario.type(screen.getByLabelText('Confirmar nova senha'), 'diferente')
    await usuario.click(screen.getByRole('button', { name: 'Alterar senha' }))

    expect(await screen.findByText('A nova senha deve ter pelo menos 8 caracteres.')).toBeInTheDocument()
    expect(screen.getByText('As senhas não conferem.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('envia senha atual e nova senha quando os dados são válidos', async () => {
    const onSubmit = renderizar()
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Senha atual'), 'karter123')
    await usuario.type(screen.getByLabelText('Nova senha'), 'novaSenha123')
    await usuario.type(screen.getByLabelText('Confirmar nova senha'), 'novaSenha123')
    await usuario.click(screen.getByRole('button', { name: 'Alterar senha' }))

    expect(onSubmit).toHaveBeenCalledWith({
      senhaAtual: 'karter123',
      novaSenha: 'novaSenha123',
    })
  })

  it('exibe no campo senhaAtual o erro retornado pela API', async () => {
    renderizar(
      vi.fn().mockRejectedValue(
        new ApiError(400, 'Dados inválidos.', [{ campo: 'senhaAtual', mensagem: 'Senha atual incorreta.' }]),
      ),
    )
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Senha atual'), 'errada123')
    await usuario.type(screen.getByLabelText('Nova senha'), 'novaSenha123')
    await usuario.type(screen.getByLabelText('Confirmar nova senha'), 'novaSenha123')
    await usuario.click(screen.getByRole('button', { name: 'Alterar senha' }))

    expect(await screen.findByText('Senha atual incorreta.')).toBeInTheDocument()
    expect(screen.getByLabelText('Senha atual')).toHaveAttribute('aria-invalid', 'true')
  })
})
