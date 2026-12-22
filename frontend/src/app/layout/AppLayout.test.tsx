import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import type { UsuarioLogado } from '@/lib/sessao'

import { AppLayout } from './AppLayout'

const mockUseSessao = vi.fn()

vi.mock('@/lib/sessao', async (importOriginal) => {
  const original = await importOriginal<typeof import('@/lib/sessao')>()
  return {
    ...original,
    useSessao: () => mockUseSessao(),
    useLogout: () => ({ mutate: vi.fn(), isPending: false }),
  }
})

function renderizar(usuario: UsuarioLogado) {
  mockUseSessao.mockReturnValue({ data: usuario, isPending: false })
  const queryClient = new QueryClient()
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={['/clientes']}>
        <Routes>
          <Route element={<AppLayout />}>
            <Route path="/clientes" element={<div>Conteúdo</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AppLayout', () => {
  it('exibe todos os itens do menu com Usuários ao final para ADMIN', () => {
    renderizar({ id: 1, nome: 'Ana Admin', email: 'admin@karter.dev', perfil: 'ADMIN' })

    const nav = screen.getByRole('navigation', { name: 'Menu principal' })
    const links = within(nav).getAllByRole('link').map((link) => link.textContent)

    expect(links).toEqual(['Painel', 'Clientes', 'Veículos', 'Disponibilidade', 'Locações', 'Financeiro', 'Usuários'])
    expect(screen.getByRole('button', { name: 'Menu do usuário Ana Admin' })).toBeInTheDocument()
  })

  it('oculta Painel, Financeiro e Usuários para FUNCIONARIO', () => {
    renderizar({ id: 2, nome: 'Fábio Funcionário', email: 'funcionario@karter.dev', perfil: 'FUNCIONARIO' })

    const nav = screen.getByRole('navigation', { name: 'Menu principal' })
    const links = within(nav).getAllByRole('link').map((link) => link.textContent)

    expect(links).toEqual(['Clientes', 'Veículos', 'Disponibilidade', 'Locações'])
    expect(screen.getByRole('button', { name: 'Menu do usuário Fábio Funcionário' })).toBeInTheDocument()
  })
})
