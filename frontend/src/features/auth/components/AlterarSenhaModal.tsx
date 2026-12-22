import { toast } from 'sonner'

import { FormModal } from '@/components/FormModal'
import { useAlterarSenha } from '@/lib/sessao'

import { AlterarSenhaForm } from './AlterarSenhaForm'

interface Props {
  aberto: boolean
  aoFechar: () => void
}

/** Modal para o usuário autenticado alterar a própria senha. Carregado sob demanda (`lazy`). */
export default function AlterarSenhaModal({ aberto, aoFechar }: Props) {
  const alterarSenha = useAlterarSenha()

  return (
    <FormModal
      aberto={aberto}
      aoFechar={aoFechar}
      titulo="Alterar senha"
      descricao="Informe sua senha atual e escolha uma nova senha."
    >
      <AlterarSenhaForm
        onCancel={aoFechar}
        onSubmit={async (dados) => {
          await alterarSenha.mutateAsync(dados)
          toast.success('Senha alterada.')
          aoFechar()
        }}
      />
    </FormModal>
  )
}
