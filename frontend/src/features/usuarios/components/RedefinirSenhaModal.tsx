import { toast } from 'sonner'

import { FormModal } from '@/components/FormModal'

import { useRedefinirSenhaUsuario, type Usuario } from '../api'
import { RedefinirSenhaForm } from './RedefinirSenhaForm'

interface Props {
  aberto: boolean
  aoFechar: () => void
  usuario: Usuario
}

/** Modal de redefinição de senha de um usuário pelo administrador. Carregado sob demanda (`lazy`). */
export default function RedefinirSenhaModal({ aberto, aoFechar, usuario }: Props) {
  const redefinirSenha = useRedefinirSenhaUsuario()

  return (
    <FormModal
      aberto={aberto}
      aoFechar={aoFechar}
      titulo="Redefinir senha"
      descricao={`Defina uma nova senha de acesso para ${usuario.nome}. A sessão atual do usuário será encerrada.`}
    >
      <RedefinirSenhaForm
        onCancel={aoFechar}
        onSubmit={async (novaSenha) => {
          await redefinirSenha.mutateAsync({ id: usuario.id, novaSenha })
          toast.success('Senha redefinida.')
          aoFechar()
        }}
      />
    </FormModal>
  )
}
