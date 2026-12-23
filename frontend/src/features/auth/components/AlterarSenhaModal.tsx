import { toast } from 'sonner'

import { FormModal, FormModalBody } from '@/components/FormModal'
import { Button } from '@/components/ui/button'
import { isContaDemoProtegida, useAlterarSenha, useSessao } from '@/lib/sessao'

import { AlterarSenhaForm } from './AlterarSenhaForm'

interface Props {
  aberto: boolean
  aoFechar: () => void
}

/** Modal para o usuário autenticado alterar a própria senha. Carregado sob demanda (`lazy`). */
export default function AlterarSenhaModal({ aberto, aoFechar }: Props) {
  const { data: usuario } = useSessao()
  const alterarSenha = useAlterarSenha()
  const contaDemoProtegida = isContaDemoProtegida(usuario?.email)

  return (
    <FormModal
      aberto={aberto}
      aoFechar={aoFechar}
      titulo="Alterar senha"
      descricao="Informe sua senha atual e escolha uma nova senha."
    >
      {contaDemoProtegida ? (
        <div className="flex min-h-0 flex-1 flex-col">
          <FormModalBody>
            <p
              role="status"
              className="rounded-lg border bg-muted px-4 py-3 text-sm leading-relaxed text-muted-foreground"
            >
              Esta é uma conta padrão do ambiente de demonstração e não pode ter a senha alterada. Para testar a troca
              de senha, crie uma conta própria em <strong className="font-semibold text-foreground">Criar conta</strong>.
            </p>
          </FormModalBody>
          <div className="flex shrink-0 justify-end border-t px-6 py-4 sm:px-7">
            <Button type="button" variant="outline" onClick={aoFechar}>
              Fechar
            </Button>
          </div>
        </div>
      ) : (
        <AlterarSenhaForm
          onCancel={aoFechar}
          onSubmit={async (dados) => {
            await alterarSenha.mutateAsync(dados)
            toast.success('Senha alterada.')
            aoFechar()
          }}
        />
      )}
    </FormModal>
  )
}
