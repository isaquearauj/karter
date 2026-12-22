import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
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

function renderizar(entrada: string | { pathname: string; search?: string; state?: unknown }) {
  const queryClient = new QueryClient()
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[entrada]}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/painel" element={<div>Painel administrativo</div>} />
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
})
