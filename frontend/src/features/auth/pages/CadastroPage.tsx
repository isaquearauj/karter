import { Link, Navigate, useNavigate } from 'react-router'
import { toast } from 'sonner'

import { CarregandoTela } from '@/components/CarregandoTela'
import { rotaInicialPorPerfil, useCadastro, useSessao } from '@/lib/sessao'

import { AuthLayout } from '../components/AuthLayout'
import { CadastroForm } from '../components/CadastroForm'

export function CadastroPage() {
  const { data: usuario, isPending, error, refetch } = useSessao()
  const cadastro = useCadastro()
  const navigate = useNavigate()

  if (isPending) {
    return <CarregandoTela />
  }

  if (error) {
    return <CarregandoTela erro={error} aoTentarNovamente={() => void refetch()} />
  }

  if (usuario) {
    return <Navigate to={rotaInicialPorPerfil(usuario.perfil)} replace />
  }

  return (
    <AuthLayout
      titulo="Criar conta"
      subtitulo="Preencha seus dados para acessar o sistema."
      rodape={
        <>
          Já tem uma conta?{' '}
          <Link to="/login" className="font-medium text-primary hover:underline">
            Entrar
          </Link>
        </>
      }
    >
      <CadastroForm
        onSubmit={async (dados) => {
          const autenticado = await cadastro.mutateAsync(dados)
          toast.success('Conta criada.')
          void navigate(rotaInicialPorPerfil(autenticado.perfil), { replace: true })
        }}
      />
    </AuthLayout>
  )
}
