import { act, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ApiError } from '@/lib/http'

import { CadastroForm } from './CadastroForm'

const AVISO_COLD_START = 'Iniciando o servidor… no primeiro acesso isso pode levar até 50 segundos.'

function renderizar(onSubmit = vi.fn().mockResolvedValue(undefined)) {
  render(<CadastroForm onSubmit={onSubmit} />)
  return onSubmit
}

describe('CadastroForm', () => {
  afterEach(() => {
    vi.useRealTimers()
  })

  it('exibe erros de validação e não envia quando os campos estão vazios', async () => {
    const onSubmit = renderizar()

    await userEvent.setup().click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(await screen.findByText('Informe o nome.')).toBeInTheDocument()
    expect(screen.getByText('Informe o e-mail.')).toBeInTheDocument()
    expect(screen.getByText('Informe a senha.')).toBeInTheDocument()
    expect(screen.getByText('Confirme a senha.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('bloqueia envio quando a senha é curta ou não confere com a confirmação', async () => {
    const onSubmit = renderizar()
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Nome completo'), 'Marina Costa')
    await usuario.type(screen.getByLabelText('E-mail'), 'marina@karter.dev')
    await usuario.type(screen.getByLabelText('Senha'), '1234567')
    await usuario.type(screen.getByLabelText('Confirmar senha'), '12345678')
    await usuario.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(await screen.findByText('A senha deve ter pelo menos 8 caracteres.')).toBeInTheDocument()
    expect(screen.getByText('As senhas não conferem.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('envia nome e e-mail normalizados e senha sem confirmação quando válido', async () => {
    const onSubmit = renderizar()
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Nome completo'), '  Marina Costa  ')
    await usuario.type(screen.getByLabelText('E-mail'), '  marina@karter.dev  ')
    await usuario.type(screen.getByLabelText('Senha'), 'segredo123')
    await usuario.type(screen.getByLabelText('Confirmar senha'), 'segredo123')
    await usuario.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(onSubmit).toHaveBeenCalledWith({
      nome: 'Marina Costa',
      email: 'marina@karter.dev',
      senha: 'segredo123',
    })
  })

  it('associa conflito 409 de e-mail duplicado ao campo de e-mail', async () => {
    const mensagem = 'Já existe um usuário cadastrado com este e-mail.'
    renderizar(vi.fn().mockRejectedValue(new ApiError(409, mensagem)))
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Nome completo'), 'Marina Costa')
    await usuario.type(screen.getByLabelText('E-mail'), 'marina@karter.dev')
    await usuario.type(screen.getByLabelText('Senha'), 'segredo123')
    await usuario.type(screen.getByLabelText('Confirmar senha'), 'segredo123')
    await usuario.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(await screen.findByText(mensagem)).toBeInTheDocument()
    expect(screen.getByLabelText('E-mail')).toHaveAttribute('aria-invalid', 'true')
  })

  it('exibe erro geral vindo da API quando não há campo associado', async () => {
    const mensagem = 'Muitas tentativas. Tente novamente em alguns minutos.'
    renderizar(vi.fn().mockRejectedValue(new ApiError(429, mensagem)))
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Nome completo'), 'Marina Costa')
    await usuario.type(screen.getByLabelText('E-mail'), 'marina@karter.dev')
    await usuario.type(screen.getByLabelText('Senha'), 'segredo123')
    await usuario.type(screen.getByLabelText('Confirmar senha'), 'segredo123')
    await usuario.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(mensagem)
  })

  it('exibe aviso de servidor iniciando quando o envio demora mais de 3 segundos', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    let concluirEnvio: (() => void) | undefined
    const onSubmit = vi.fn(
      () =>
        new Promise<void>((resolve) => {
          concluirEnvio = resolve
        }),
    )
    renderizar(onSubmit)
    const usuario = userEvent.setup({ advanceTimers: (ms) => vi.advanceTimersByTime(ms) })

    await usuario.type(screen.getByLabelText('Nome completo'), 'Marina Costa')
    await usuario.type(screen.getByLabelText('E-mail'), 'marina@karter.dev')
    await usuario.type(screen.getByLabelText('Senha'), 'segredo123')
    await usuario.type(screen.getByLabelText('Confirmar senha'), 'segredo123')
    await usuario.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(screen.getByRole('button', { name: 'Criando conta…' })).toBeDisabled()
    expect(screen.queryByText(AVISO_COLD_START)).not.toBeInTheDocument()

    act(() => {
      vi.advanceTimersByTime(3_000)
    })
    expect(screen.getByText(AVISO_COLD_START)).toBeInTheDocument()

    await act(async () => {
      concluirEnvio?.()
    })
    expect(screen.queryByText(AVISO_COLD_START)).not.toBeInTheDocument()
  })
})
