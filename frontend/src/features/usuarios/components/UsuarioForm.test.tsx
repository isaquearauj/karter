import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

import { ApiError } from '@/lib/http'

import { UsuarioForm } from './UsuarioForm'

describe('UsuarioForm (cadastro)', () => {
  it('exibe erros de validação e não envia quando os campos estão vazios', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined)
    render(<UsuarioForm modo="cadastro" rotuloEnviar="Cadastrar usuário" onSubmit={onSubmit} onCancel={vi.fn()} />)

    await userEvent.setup().click(screen.getByRole('button', { name: 'Cadastrar usuário' }))

    expect(await screen.findByText('Informe o nome.')).toBeInTheDocument()
    expect(screen.getByText('Informe o e-mail.')).toBeInTheDocument()
    expect(screen.getByText('Informe a senha.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('envia os dados válidos de cadastro com perfil selecionado', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined)
    render(<UsuarioForm modo="cadastro" rotuloEnviar="Cadastrar usuário" onSubmit={onSubmit} onCancel={vi.fn()} />)
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Nome completo'), 'Carla Oliveira')
    await usuario.type(screen.getByLabelText('E-mail'), 'carla@karter.dev')
    await usuario.click(screen.getByLabelText('Perfil'))
    await usuario.click(screen.getByRole('option', { name: 'Administrador' }))
    await usuario.type(screen.getByLabelText('Senha'), 'senhaForte123')
    await usuario.click(screen.getByRole('button', { name: 'Cadastrar usuário' }))

    expect(onSubmit).toHaveBeenCalledWith({
      nome: 'Carla Oliveira',
      email: 'carla@karter.dev',
      perfil: 'ADMIN',
      senha: 'senhaForte123',
    })
  })

  it('mostra no campo e-mail o erro 409 de e-mail duplicado vindo da API', async () => {
    const mensagem = 'Já existe um usuário cadastrado com este e-mail.'
    const onSubmit = vi.fn().mockRejectedValue(new ApiError(409, mensagem))
    render(<UsuarioForm modo="cadastro" rotuloEnviar="Cadastrar usuário" onSubmit={onSubmit} onCancel={vi.fn()} />)
    const usuario = userEvent.setup()

    await usuario.type(screen.getByLabelText('Nome completo'), 'Carla Oliveira')
    await usuario.type(screen.getByLabelText('E-mail'), 'admin@karter.dev')
    await usuario.type(screen.getByLabelText('Senha'), 'senhaForte123')
    await usuario.click(screen.getByRole('button', { name: 'Cadastrar usuário' }))

    expect(await screen.findByText(mensagem)).toBeInTheDocument()
    expect(screen.getByLabelText('E-mail')).toHaveAttribute('aria-invalid', 'true')
  })
})

describe('UsuarioForm (edição)', () => {
  const iniciais = {
    nome: 'Fábio Funcionário',
    email: 'funcionario@karter.dev',
    perfil: 'FUNCIONARIO' as const,
    ativo: true,
  }

  it('preenche os valores iniciais e envia a atualização com a situação escolhida', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined)
    render(
      <UsuarioForm
        modo="edicao"
        valoresIniciais={iniciais}
        rotuloEnviar="Salvar alterações"
        onSubmit={onSubmit}
        onCancel={vi.fn()}
      />,
    )
    const usuario = userEvent.setup()

    const campoNome = screen.getByLabelText('Nome completo')
    expect(campoNome).toHaveValue('Fábio Funcionário')
    await usuario.clear(campoNome)
    await usuario.type(campoNome, 'Fábio Silva')
    await usuario.click(screen.getByLabelText('Situação'))
    await usuario.click(screen.getByRole('option', { name: 'Inativo' }))
    await usuario.click(screen.getByRole('button', { name: 'Salvar alterações' }))

    expect(onSubmit).toHaveBeenCalledWith({
      nome: 'Fábio Silva',
      email: 'funcionario@karter.dev',
      perfil: 'FUNCIONARIO',
      ativo: false,
    })
  })

  it('mostra erro 409 de regra de negócio (não e-mail) como erro geral do formulário', async () => {
    const mensagem = 'Você não pode desativar ou rebaixar o seu próprio usuário.'
    const onSubmit = vi.fn().mockRejectedValue(new ApiError(409, mensagem))
    render(
      <UsuarioForm
        modo="edicao"
        valoresIniciais={{ ...iniciais, perfil: 'ADMIN' }}
        rotuloEnviar="Salvar alterações"
        onSubmit={onSubmit}
        onCancel={vi.fn()}
      />,
    )

    await userEvent.setup().click(screen.getByRole('button', { name: 'Salvar alterações' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(mensagem)
    expect(screen.getByLabelText('E-mail')).toHaveAttribute('aria-invalid', 'false')
  })
})
