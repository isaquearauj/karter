import { KeyRoundIcon, PencilIcon, PlusIcon } from 'lucide-react'
import { lazy, Suspense, useState } from 'react'

import { DataTable, type Coluna } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { Pagination } from '@/components/Pagination'
import { BotaoEditar } from '@/components/RowActions'
import { SearchInput } from '@/components/SearchInput'
import { Tooltip } from '@/components/Tooltip'
import { Button } from '@/components/ui/button'
import { isContaDemoProtegida } from '@/lib/sessao'
import { useValorAtrasado } from '@/lib/useValorAtrasado'

import { useUsuarios, type Usuario } from '../api'
import { PerfilUsuarioBadge } from '../components/PerfilUsuarioBadge'
import { SituacaoUsuarioBadge } from '../components/SituacaoUsuarioBadge'

const UsuarioFormModal = lazy(() => import('../components/UsuarioFormModal'))
const RedefinirSenhaModal = lazy(() => import('../components/RedefinirSenhaModal'))

const COLUNAS: Coluna<Usuario>[] = [
  {
    cabecalho: 'Nome',
    celula: (u) => (
      <span className="inline-flex items-center gap-2">
        <span>{u.nome}</span>
        {isContaDemoProtegida(u.email) && (
          <span className="rounded-full bg-muted px-2 py-0.5 text-xs font-medium text-muted-foreground">
            Demo
          </span>
        )}
      </span>
    ),
    principal: true,
  },
  { cabecalho: 'E-mail', celula: (u) => u.email },
  { cabecalho: 'Perfil', celula: (u) => <PerfilUsuarioBadge perfil={u.perfil} />, largura: 'w-40' },
  { cabecalho: 'Situação', celula: (u) => <SituacaoUsuarioBadge ativo={u.ativo} />, largura: 'w-32' },
]

interface ModalFormulario {
  sessao: number
  aberto: boolean
  usuario: Usuario | null
}

interface ModalSenha {
  sessao: number
  aberto: boolean
  usuario: Usuario
}

export function UsuariosPage() {
  const [busca, setBusca] = useState('')
  const [pagina, setPagina] = useState(0)
  const [modalFormulario, setModalFormulario] = useState<ModalFormulario | null>(null)
  const [modalSenha, setModalSenha] = useState<ModalSenha | null>(null)

  const buscaAplicada = useValorAtrasado(busca.trim())
  const { data, isPending, error, refetch } = useUsuarios({ busca: buscaAplicada, pagina })

  function abrirModalFormulario(usuario: Usuario | null) {
    setModalFormulario((atual) => ({ sessao: (atual?.sessao ?? 0) + 1, aberto: true, usuario }))
  }

  function abrirModalSenha(usuario: Usuario) {
    setModalSenha((atual) => ({ sessao: (atual?.sessao ?? 0) + 1, aberto: true, usuario }))
  }

  const contagem =
    data && `${data.totalItens} ${buscaAplicada ? 'encontrados' : 'cadastrados'}`.replace(/^1 (\w+)s$/, '1 $1')

  return (
    <>
      <PageHeader titulo="Usuários" contagem={contagem}>
        <SearchInput
          rotulo="Buscar por nome ou e-mail"
          valor={busca}
          aoMudar={(valor) => {
            setBusca(valor)
            setPagina(0)
          }}
        />
        <Button onClick={() => abrirModalFormulario(null)}>
          <PlusIcon /> Novo usuário
        </Button>
      </PageHeader>

      <DataTable
        colunas={COLUNAS}
        dados={data?.itens}
        chave={(usuario) => usuario.id}
        carregando={isPending}
        erro={error}
        aoTentarNovamente={() => refetch()}
        vazio={
          buscaAplicada ? `Nenhum usuário encontrado para "${buscaAplicada}".` : 'Nenhum usuário cadastrado ainda.'
        }
        acoes={(usuario) => {
          if (isContaDemoProtegida(usuario.email)) {
            return (
              <>
                <Tooltip texto="Conta padrão da demonstração (protegida)">
                  <span className="inline-flex">
                    <Button
                      variant="ghost"
                      size="icon"
                      disabled
                      aria-label={`Editar ${usuario.nome} (protegida na demonstração)`}
                    >
                      <PencilIcon />
                    </Button>
                  </span>
                </Tooltip>
                <Tooltip texto="Conta padrão da demonstração (protegida)">
                  <span className="inline-flex">
                    <Button
                      variant="ghost"
                      size="icon"
                      disabled
                      aria-label={`Redefinir senha de ${usuario.nome} (protegida na demonstração)`}
                    >
                      <KeyRoundIcon />
                    </Button>
                  </span>
                </Tooltip>
              </>
            )
          }
          return (
            <>
              <BotaoEditar rotulo={`Editar ${usuario.nome}`} onClick={() => abrirModalFormulario(usuario)} />
              <Tooltip texto="Redefinir senha">
                <Button
                  variant="ghost"
                  size="icon"
                  aria-label={`Redefinir senha de ${usuario.nome}`}
                  className="hover:bg-foreground/10"
                  onClick={() => abrirModalSenha(usuario)}
                >
                  <KeyRoundIcon />
                </Button>
              </Tooltip>
            </>
          )
        }}
      />

      {data && <Pagination pagina={data.pagina} totalPaginas={data.totalPaginas} aoMudar={setPagina} />}

      {modalFormulario && (
        <Suspense fallback={null}>
          <UsuarioFormModal
            key={modalFormulario.sessao}
            aberto={modalFormulario.aberto}
            usuario={modalFormulario.usuario}
            aoFechar={() => setModalFormulario((atual) => atual && { ...atual, aberto: false })}
          />
        </Suspense>
      )}

      {modalSenha && (
        <Suspense fallback={null}>
          <RedefinirSenhaModal
            key={modalSenha.sessao}
            aberto={modalSenha.aberto}
            usuario={modalSenha.usuario}
            aoFechar={() => setModalSenha((atual) => atual && { ...atual, aberto: false })}
          />
        </Suspense>
      )}
    </>
  )
}
