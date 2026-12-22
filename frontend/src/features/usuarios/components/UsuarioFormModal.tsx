import { toast } from 'sonner'

import { FormModal } from '@/components/FormModal'

import { useAtualizarUsuario, useCriarUsuario, type Usuario } from '../api'
import { UsuarioForm } from './UsuarioForm'

interface Props {
  aberto: boolean
  aoFechar: () => void
  /** Usuário em edição; `null` para cadastrar um novo. */
  usuario: Usuario | null
}

/** Modal de cadastro e edição de usuário. Carregado sob demanda pela listagem (`lazy`). */
export default function UsuarioFormModal({ aberto, aoFechar, usuario }: Props) {
  const criar = useCriarUsuario()
  const atualizar = useAtualizarUsuario()

  return (
    <FormModal
      aberto={aberto}
      aoFechar={aoFechar}
      titulo={usuario ? 'Editar usuário' : 'Novo usuário'}
      descricao={
        usuario
          ? 'Atualize os dados, o perfil ou a situação do usuário.'
          : 'Cadastre um novo membro da equipe com acesso ao sistema.'
      }
    >
      {usuario ? (
        <UsuarioForm
          modo="edicao"
          valoresIniciais={{
            nome: usuario.nome,
            email: usuario.email,
            perfil: usuario.perfil,
            ativo: usuario.ativo,
          }}
          rotuloEnviar="Salvar alterações"
          onCancel={aoFechar}
          onSubmit={async (dados) => {
            await atualizar.mutateAsync({ id: usuario.id, dados })
            toast.success('Usuário atualizado.')
            aoFechar()
          }}
        />
      ) : (
        <UsuarioForm
          modo="cadastro"
          rotuloEnviar="Cadastrar usuário"
          onCancel={aoFechar}
          onSubmit={async (dados) => {
            await criar.mutateAsync(dados)
            toast.success('Usuário cadastrado.')
            aoFechar()
          }}
        />
      )}
    </FormModal>
  )
}
