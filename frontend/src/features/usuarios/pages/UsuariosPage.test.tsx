import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { TooltipProvider } from '@/components/ui/tooltip'

import type { Usuario } from '../api'
import { UsuariosPage } from './UsuariosPage'

const mockUsuarios: Usuario[] = [
  {
    id: 1,
    nome: 'Ana Admin',
    email: 'admin@karter.dev',
    perfil: 'ADMIN',
    ativo: true,
    criadoEm: '2026-12-01T10:00:00Z',
    atualizadoEm: '2026-12-01T10:00:00Z',
  },
  {
    id: 2,
    nome: 'Fábio Funcionário',
    email: 'funcionario@karter.dev',
    perfil: 'FUNCIONARIO',
    ativo: false,
    criadoEm: '2026-12-01T10:00:00Z',
    atualizadoEm: '2026-12-01T10:00:00Z',
  },
]

vi.mock('../api', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api')>()
  return {
    ...original,
    useUsuarios: () => ({
      data: { itens: mockUsuarios, pagina: 0, tamanho: 20, totalItens: 2, totalPaginas: 1 },
      isPending: false,
      error: null,
      refetch: vi.fn(),
    }),
  }
})

describe('UsuariosPage', () => {
  it('lista os usuários com selos de perfil e situação, ações de editar e redefinir senha, sem exclusão', () => {
    const queryClient = new QueryClient()
    render(
      <QueryClientProvider client={queryClient}>
        <TooltipProvider>
          <MemoryRouter>
            <UsuariosPage />
          </MemoryRouter>
        </TooltipProvider>
      </QueryClientProvider>,
    )

    expect(screen.getByRole('heading', { name: 'Usuários' })).toBeInTheDocument()
    expect(screen.getByText('2 cadastrados')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Novo usuário' })).toBeInTheDocument()

    expect(screen.getByText('Ana Admin')).toBeInTheDocument()
    expect(screen.getByText('Administrador')).toBeInTheDocument()
    expect(screen.getByText('Ativo')).toBeInTheDocument()

    expect(screen.getByText('Fábio Funcionário')).toBeInTheDocument()
    expect(screen.getByText('Funcionário')).toBeInTheDocument()
    expect(screen.getByText('Inativo')).toBeInTheDocument()

    expect(screen.getByRole('button', { name: 'Editar Ana Admin' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Redefinir senha de Ana Admin' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Excluir/ })).not.toBeInTheDocument()
  })
})
