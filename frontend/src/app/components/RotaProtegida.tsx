import { Navigate, Outlet, useLocation } from 'react-router'

import { CarregandoTela } from '@/components/CarregandoTela'
import {
  isSessaoSendoEncerrada,
  rotaInicialPorPerfil,
  sanitizarDestinoVoltar,
  useSessao,
  type PerfilUsuario,
} from '@/lib/sessao'

interface Props {
  /** Quando informado, restringe a rota aos perfis listados. */
  perfisPermitidos?: PerfilUsuario[]
}

/**
 * Guarda de rota da aplicação. Garante sessão ativa e, quando informado,
 * valida se o perfil do usuário tem acesso à rota.
 */
export function RotaProtegida({ perfisPermitidos }: Props) {
  const { data: usuario, isPending, error, refetch } = useSessao()
  const location = useLocation()

  if (isPending) {
    return <CarregandoTela />
  }

  if (error) {
    return <CarregandoTela erro={error} aoTentarNovamente={() => void refetch()} />
  }

  if (!usuario) {
    if (isSessaoSendoEncerrada()) {
      return null
    }
    const rotaAtual = `${location.pathname}${location.search}${location.hash}`
    const voltar = location.pathname !== '/' ? sanitizarDestinoVoltar(rotaAtual) : null
    const destino = voltar ? `/login?voltar=${encodeURIComponent(voltar)}` : '/login'
    return <Navigate to={destino} replace />
  }

  if (perfisPermitidos && !perfisPermitidos.includes(usuario.perfil)) {
    return <Navigate to={rotaInicialPorPerfil(usuario.perfil)} replace />
  }

  return <Outlet />
}

/** Redireciona `/` para a rota inicial correspondente ao perfil autenticado. */
export function RotaInicial() {
  const { data: usuario } = useSessao()
  if (!usuario) return <Navigate to="/login" replace />
  return <Navigate to={rotaInicialPorPerfil(usuario.perfil)} replace />
}
