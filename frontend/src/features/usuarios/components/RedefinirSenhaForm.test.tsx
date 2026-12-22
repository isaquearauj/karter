import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

import { RedefinirSenhaForm } from './RedefinirSenhaForm'

describe('RedefinirSenhaForm', () => {
  it('valida tamanho mínimo e confirmação antes de enviar', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined)
    render(<RedefinirSenhaForm onSubmit={onSubmit} onCancel={vi.fn()} />)
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Nova senha'), '12345')
    await usuario.type(screen.getByLabelText('Confirmar nova senha'), 'outra')
    await usuario.click(screen.getByRole('button', { name: 'Redefinir senha' }))

    expect(await screen.findByText('A nova senha deve ter pelo menos 8 caracteres.')).toBeInTheDocument()
    expect(screen.getByText('As senhas não conferem.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('envia a nova senha quando os campos conferem', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined)
    render(<RedefinirSenhaForm onSubmit={onSubmit} onCancel={vi.fn()} />)
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Nova senha'), 'novaSenha123')
    await usuario.type(screen.getByLabelText('Confirmar nova senha'), 'novaSenha123')
    await usuario.click(screen.getByRole('button', { name: 'Redefinir senha' }))

    expect(onSubmit).toHaveBeenCalledWith('novaSenha123')
  })
})
