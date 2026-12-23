import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { toast } from 'sonner'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import type { UsuarioLogado } from '@/lib/sessao'

import { CadastroPage } from './CadastroPage'

const mockUseSessao = vi.fn()
const mockUseCadastro = vi.fn()

vi.mock('@/lib/sessao', async (importOriginal) => {
  const original = await importOriginal<typeof import('@/lib/sessao')>()
  return {
    ...original,
    useSessao: () => mockUseSessao(),
    useCadastro: () => mockUseCadastro(),
  }
})

const ADMIN: UsuarioLogado = { id: 1, nome: 'Ana Admin', email: 'admin@karter.dev', perfil: 'ADMIN' }
const FUNCIONARIO: UsuarioLogado = {
  id: 3,
  nome: 'Marina Costa',
  email: 'marina@karter.dev',
  perfil: 'FUNCIONARIO',
}

function renderizar() {
  const queryClient = new QueryClient()
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={['/cadastro']}>
        <Routes>
          <Route path="/cadastro" element={<CadastroPage />} />
          <Route path="/login" element={<div>Tela de login</div>} />
          <Route path="/painel" element={<div>Painel administrativo</div>} />
          <Route path="/locacoes" element={<div>Lista de locações</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('CadastroPage', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('redireciona usuário já autenticado para a rota inicial do perfil', () => {
    mockUseSessao.mockReturnValue({ data: ADMIN, isPending: false, error: null, refetch: vi.fn() })
    mockUseCadastro.mockReturnValue({ mutateAsync: vi.fn() })

    renderizar()

    expect(screen.getByText('Painel administrativo')).toBeInTheDocument()
  })

  it('exibe tela de carregamento enquanto a sessão está pendente', () => {
    mockUseSessao.mockReturnValue({ data: undefined, isPending: true, error: null, refetch: vi.fn() })
    mockUseCadastro.mockReturnValue({ mutateAsync: vi.fn() })

    renderizar()

    expect(screen.getByRole('status')).toBeInTheDocument()
  })

  it('cria a conta, exibe toast de sucesso e redireciona para /locacoes', async () => {
    const mutateAsync = vi.fn().mockResolvedValue(FUNCIONARIO)
    const toastSuccess = vi.spyOn(toast, 'success')
    mockUseSessao.mockReturnValue({ data: null, isPending: false, error: null, refetch: vi.fn() })
    mockUseCadastro.mockReturnValue({ mutateAsync })

    renderizar()

    const usuario = userEvent.setup()
    await usuario.type(screen.getByLabelText('Nome completo'), 'Marina Costa')
    await usuario.type(screen.getByLabelText('E-mail'), 'marina@karter.dev')
    await usuario.type(screen.getByLabelText('Senha'), 'segredo123')
    await usuario.type(screen.getByLabelText('Confirmar senha'), 'segredo123')
    await usuario.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(mutateAsync).toHaveBeenCalledWith({
      nome: 'Marina Costa',
      email: 'marina@karter.dev',
      senha: 'segredo123',
    })
    expect(await screen.findByText('Lista de locações')).toBeInTheDocument()
    expect(toastSuccess).toHaveBeenCalledWith('Conta criada.')
  })

  it('oferece link para voltar à tela de login', async () => {
    mockUseSessao.mockReturnValue({ data: null, isPending: false, error: null, refetch: vi.fn() })
    mockUseCadastro.mockReturnValue({ mutateAsync: vi.fn() })

    renderizar()

    await userEvent.setup().click(screen.getByRole('link', { name: 'Entrar' }))

    expect(await screen.findByText('Tela de login')).toBeInTheDocument()
  })
})
