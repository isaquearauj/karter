import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

import { ApiError } from '@/lib/http'

import { LoginForm } from './LoginForm'

function renderizar(onSubmit = vi.fn().mockResolvedValue(undefined)) {
  render(<LoginForm onSubmit={onSubmit} />)
  return onSubmit
}

describe('LoginForm', () => {
  it('exibe erros de validação e não envia quando os campos estão vazios', async () => {
    const onSubmit = renderizar()

    await userEvent.setup().click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByText('Informe o e-mail.')).toBeInTheDocument()
    expect(screen.getByText('Informe a senha.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('envia e-mail normalizado sem espaços e a senha informada', async () => {
    const onSubmit = renderizar()
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('E-mail'), '  admin@karter.dev  ')
    await usuario.type(screen.getByLabelText('Senha'), 'karter123')
    await usuario.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(onSubmit).toHaveBeenCalledWith({
      email: 'admin@karter.dev',
      senha: 'karter123',
    })
  })

  it('exibe erro geral vindo da API em credenciais inválidas ou bloqueio 429', async () => {
    const mensagem = 'Muitas tentativas de login. Tente novamente em alguns minutos.'
    renderizar(vi.fn().mockRejectedValue(new ApiError(429, mensagem)))
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('E-mail'), 'admin@karter.dev')
    await usuario.type(screen.getByLabelText('Senha'), 'senha-errada')
    await usuario.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(mensagem)
  })
})
