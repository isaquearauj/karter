import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router'

import { CarregandoTela } from '@/components/CarregandoTela'
import { rotaInicialPorPerfil, sanitizarDestinoVoltar, useLogin, useSessao } from '@/lib/sessao'

import { AuthLayout } from '../components/AuthLayout'
import { LoginForm } from '../components/LoginForm'

interface Props {
  modoDemo?: boolean
}

function extrairAvisoSessao(state: unknown): string | null {
  if (typeof state !== 'object' || state === null || !('avisoSessaoExpirada' in state)) return null
  const aviso = (state as { avisoSessaoExpirada?: unknown }).avisoSessaoExpirada
  return typeof aviso === 'string' && aviso.length > 0 ? aviso : null
}

export function LoginPage({ modoDemo = import.meta.env.VITE_DEMO_MODE === 'true' }: Props = {}) {
  const { data: usuario, isPending, error, refetch } = useSessao()
  const login = useLogin()
  const navigate = useNavigate()
  const location = useLocation()
  const [searchParams] = useSearchParams()

  const destinoVoltar = sanitizarDestinoVoltar(searchParams.get('voltar'))
  const avisoSessao = extrairAvisoSessao(location.state)

  if (isPending) {
    return <CarregandoTela />
  }

  if (error) {
    return <CarregandoTela erro={error} aoTentarNovamente={() => void refetch()} />
  }

  if (usuario) {
    return <Navigate to={destinoVoltar ?? rotaInicialPorPerfil(usuario.perfil)} replace />
  }

  return (
    <AuthLayout
      titulo="Entrar"
      subtitulo="Informe seu e-mail e sua senha para acessar o sistema."
      rodape={
        <>
          Ainda não tem conta?{' '}
          <Link to="/cadastro" className="font-medium text-primary hover:underline">
            Criar conta
          </Link>
        </>
      }
    >
      {avisoSessao && (
        <div
          role="status"
          className="mb-6 rounded-lg border border-accent-foreground/20 bg-accent px-4 py-3 font-medium text-accent-foreground"
        >
          {avisoSessao}
        </div>
      )}

      <LoginForm
        modoDemo={modoDemo}
        onSubmit={async (credenciais) => {
          const autenticado = await login.mutateAsync(credenciais)
          const destino = destinoVoltar ?? rotaInicialPorPerfil(autenticado.perfil)
          void navigate(destino, { replace: true })
        }}
      />
    </AuthLayout>
  )
}
