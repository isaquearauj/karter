import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { MENSAGEM_SESSAO_EXPIRADA, type UsuarioLogado } from '@/lib/sessao'

import { LoginPage } from './LoginPage'

const mockUseSessao = vi.fn()
const mockUseLogin = vi.fn()

vi.mock('@/lib/sessao', async (importOriginal) => {
  const original = await importOriginal<typeof import('@/lib/sessao')>()
  return {
    ...original,
    useSessao: () => mockUseSessao(),
    useLogin: () => mockUseLogin(),
  }
})

const ADMIN: UsuarioLogado = { id: 1, nome: 'Ana Admin', email: 'admin@karter.dev', perfil: 'ADMIN' }
const FUNCIONARIO: UsuarioLogado = {
  id: 2,
  nome: 'Fábio Funcionário',
  email: 'funcionario@karter.dev',
  perfil: 'FUNCIONARIO',
}

function renderizar(
  entrada: string | { pathname: string; search?: string; state?: unknown },
  modoDemo?: boolean,
) {
  const queryClient = new QueryClient()
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[entrada]}>
        <Routes>
          <Route path="/login" element={<LoginPage modoDemo={modoDemo} />} />
          <Route path="/cadastro" element={<div>Tela de cadastro</div>} />
          <Route path="/painel" element={<div>Painel administrativo</div>} />
          <Route path="/locacoes" element={<div>Lista de locações</div>} />
          <Route path="/clientes" element={<div>Lista de clientes</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('LoginPage', () => {
  it('exibe o aviso de sessão expirada recebido pelo estado da navegação', () => {
    mockUseSessao.mockReturnValue({ data: null, isPending: false })
    mockUseLogin.mockReturnValue({ mutateAsync: vi.fn() })

    renderizar({ pathname: '/login', state: { avisoSessaoExpirada: MENSAGEM_SESSAO_EXPIRADA } })

    expect(screen.getByRole('status')).toHaveTextContent(MENSAGEM_SESSAO_EXPIRADA)
    expect(screen.getByRole('heading', { name: 'Entrar' })).toBeInTheDocument()
  })

  it('redireciona usuário já autenticado para ?voltar= quando o caminho é interno', () => {
    mockUseSessao.mockReturnValue({ data: ADMIN, isPending: false })
    mockUseLogin.mockReturnValue({ mutateAsync: vi.fn() })

    renderizar('/login?voltar=%2Fclientes')

    expect(screen.getByText('Lista de clientes')).toBeInTheDocument()
  })

  it('ignora ?voltar= externo para evitar open redirect e usa a rota inicial do perfil', () => {
    mockUseSessao.mockReturnValue({ data: ADMIN, isPending: false })
    mockUseLogin.mockReturnValue({ mutateAsync: vi.fn() })

    renderizar('/login?voltar=%2F%2Fevil.example%2Froubo')

    expect(screen.getByText('Painel administrativo')).toBeInTheDocument()
  })

  it('não exibe bloco de demonstração fora do modo demo', () => {
    mockUseSessao.mockReturnValue({ data: null, isPending: false })
    mockUseLogin.mockReturnValue({ mutateAsync: vi.fn() })

    renderizar('/login', false)

    expect(screen.queryByText('Ambiente de demonstração')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Administrador/ })).not.toBeInTheDocument()
  })

  it('autentica em um clique no modo demo sem expor a senha na tela', async () => {
    const mutateAsync = vi.fn().mockResolvedValue(ADMIN)
    mockUseSessao.mockReturnValue({ data: null, isPending: false })
    mockUseLogin.mockReturnValue({ mutateAsync })

    renderizar('/login', true)

    expect(screen.getByText('Ambiente de demonstração')).toBeInTheDocument()
    expect(
      screen.getByText('Entre em um clique para explorar o sistema. Os dados são restaurados diariamente.'),
    ).toBeInTheDocument()
    expect(screen.queryByText(/karter123/i)).not.toBeInTheDocument()

    await userEvent.setup().click(screen.getByRole('button', { name: /Administrador/ }))

    expect(mutateAsync).toHaveBeenCalledWith({
      email: 'admin@karter.dev',
      senha: 'karter123',
    })
    expect(await screen.findByText('Painel administrativo')).toBeInTheDocument()
  })

  it('oferece link para a tela de cadastro', async () => {
    mockUseSessao.mockReturnValue({ data: null, isPending: false })
    mockUseLogin.mockReturnValue({ mutateAsync: vi.fn() })

    renderizar('/login', false)

    await userEvent.setup().click(screen.getByRole('link', { name: 'Criar conta' }))

    expect(await screen.findByText('Tela de cadastro')).toBeInTheDocument()
  })

  it('autentica como funcionário pelo botão rápido no modo demo', async () => {
    const mutateAsync = vi.fn().mockResolvedValue(FUNCIONARIO)
    mockUseSessao.mockReturnValue({ data: null, isPending: false })
    mockUseLogin.mockReturnValue({ mutateAsync })

    renderizar('/login', true)

    await userEvent.setup().click(screen.getByRole('button', { name: /Funcionário/ }))

    expect(mutateAsync).toHaveBeenCalledWith({
      email: 'funcionario@karter.dev',
      senha: 'karter123',
    })
    expect(await screen.findByText('Lista de locações')).toBeInTheDocument()
  })
})
