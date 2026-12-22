import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import type { UsuarioLogado } from '@/lib/sessao'

import { RotaInicial, RotaProtegida } from './RotaProtegida'

const mockUseSessao = vi.fn()

vi.mock('@/lib/sessao', async (importOriginal) => {
  const original = await importOriginal<typeof import('@/lib/sessao')>()
  return {
    ...original,
    useSessao: () => mockUseSessao(),
  }
})

function LoginStub() {
  const location = useLocation()
  return <div>Tela de login ({location.search})</div>
}

function renderizar(rotaInicial: string) {
  render(
    <MemoryRouter initialEntries={[rotaInicial]}>
      <Routes>
        <Route path="/login" element={<LoginStub />} />
        <Route element={<RotaProtegida />}>
          <Route index element={<RotaInicial />} />
          <Route path="/clientes" element={<div>Página de clientes</div>} />
          <Route path="/locacoes" element={<div>Página de locações</div>} />
          <Route element={<RotaProtegida perfisPermitidos={['ADMIN']} />}>
            <Route path="/painel" element={<div>Página do painel</div>} />
            <Route path="/usuarios" element={<div>Página de usuários</div>} />
          </Route>
        </Route>
      </Routes>
    </MemoryRouter>,
  )
}

const ADMIN: UsuarioLogado = { id: 1, nome: 'Ana Admin', email: 'admin@karter.dev', perfil: 'ADMIN' }
const FUNCIONARIO: UsuarioLogado = {
  id: 2,
  nome: 'Fábio Funcionário',
  email: 'funcionario@karter.dev',
  perfil: 'FUNCIONARIO',
}

describe('RotaProtegida', () => {
  it('exibe estado de carregamento enquanto a sessão é verificada sem piscar o login', () => {
    mockUseSessao.mockReturnValue({ data: undefined, isPending: true, error: null, refetch: vi.fn() })

    renderizar('/clientes')

    expect(screen.getByText('Verificando sessão…')).toBeInTheDocument()
    expect(screen.queryByText(/Tela de login/)).not.toBeInTheDocument()
  })

  it('redireciona usuário sem sessão para /login preservando a rota no parâmetro voltar', () => {
    mockUseSessao.mockReturnValue({ data: null, isPending: false, error: null, refetch: vi.fn() })

    renderizar('/clientes?pagina=2')

    expect(screen.getByText('Tela de login (?voltar=%2Fclientes%3Fpagina%3D2)')).toBeInTheDocument()
  })

  it('redireciona FUNCIONARIO para sua rota inicial ao tentar acessar rota de ADMIN', () => {
    mockUseSessao.mockReturnValue({ data: FUNCIONARIO, isPending: false, error: null, refetch: vi.fn() })

    renderizar('/usuarios')

    expect(screen.getByText('Página de locações')).toBeInTheDocument()
  })

  it('permite que ADMIN acesse rotas exclusivas de ADMIN', () => {
    mockUseSessao.mockReturnValue({ data: ADMIN, isPending: false, error: null, refetch: vi.fn() })

    renderizar('/usuarios')

    expect(screen.getByText('Página de usuários')).toBeInTheDocument()
  })

  it('direciona / para /painel quando ADMIN e /locacoes quando FUNCIONARIO', () => {
    mockUseSessao.mockReturnValue({ data: ADMIN, isPending: false, error: null, refetch: vi.fn() })
    const { unmount } = render(
      <MemoryRouter initialEntries={['/']}>
        <Routes>
          <Route element={<RotaProtegida />}>
            <Route index element={<RotaInicial />} />
            <Route path="/painel" element={<div>Página do painel</div>} />
            <Route path="/locacoes" element={<div>Página de locações</div>} />
          </Route>
        </Routes>
      </MemoryRouter>,
    )
    expect(screen.getByText('Página do painel')).toBeInTheDocument()
    unmount()

    mockUseSessao.mockReturnValue({ data: FUNCIONARIO, isPending: false, error: null, refetch: vi.fn() })
    renderizar('/')
    expect(screen.getByText('Página de locações')).toBeInTheDocument()
  })
})
