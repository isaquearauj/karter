import { createBrowserRouter, type RouteObject } from 'react-router'

import { CadastroPage } from '@/features/auth/pages/CadastroPage'
import { LoginPage } from '@/features/auth/pages/LoginPage'
import { ClientesPage } from '@/features/clientes/pages/ClientesPage'
import { FinanceiroPage } from '@/features/financeiro/pages/FinanceiroPage'
import { PainelPage } from '@/features/indicadores/pages/PainelPage'
import { LocacoesPage } from '@/features/locacoes/pages/LocacoesPage'
import { UsuariosPage } from '@/features/usuarios/pages/UsuariosPage'
import { DisponibilidadePage } from '@/features/veiculos/pages/DisponibilidadePage'
import { VeiculosPage } from '@/features/veiculos/pages/VeiculosPage'

import { RotaInicial, RotaProtegida } from './components/RotaProtegida'
import { AppLayout } from './layout/AppLayout'
import { NotFoundPage } from './pages/NotFoundPage'

/**
 * Todas as rotas da aplicação. Cada módulo tem UMA rota de listagem;
 * cadastro, edição e exclusão acontecem em modal sobre ela.
 */
export const rotas: RouteObject[] = [
  { path: '/login', element: <LoginPage /> },
  { path: '/cadastro', element: <CadastroPage /> },
  {
    element: <RotaProtegida />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { index: true, element: <RotaInicial /> },
          { path: 'clientes', element: <ClientesPage /> },
          { path: 'veiculos', element: <VeiculosPage /> },
          { path: 'disponibilidade', element: <DisponibilidadePage /> },
          { path: 'locacoes', element: <LocacoesPage /> },
          {
            element: <RotaProtegida perfisPermitidos={['ADMIN']} />,
            children: [
              { path: 'painel', element: <PainelPage /> },
              { path: 'financeiro', element: <FinanceiroPage /> },
              { path: 'usuarios', element: <UsuariosPage /> },
            ],
          },
          { path: '*', element: <NotFoundPage /> },
        ],
      },
    ],
  },
]

export const router = createBrowserRouter(rotas)
