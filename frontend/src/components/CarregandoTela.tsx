import { MarcaKarter } from '@/components/MarcaKarter'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { mensagemDeErro } from '@/lib/http'

interface Props {
  erro?: unknown
  aoTentarNovamente?: () => void
}

/**
 * Tela de espera exibida enquanto a sessão inicial é verificada, evitando
 * piscar a tela de login para usuários já autenticados.
 */
export function CarregandoTela({ erro, aoTentarNovamente }: Props) {
  return (
    <div className="flex min-h-svh flex-col items-center justify-center bg-background px-6 text-center">
      <MarcaKarter tamanho="lg" />

      {erro ? (
        <div className="mt-6 flex max-w-sm flex-col items-center gap-4">
          <p role="alert" className="font-medium text-destructive">
            {mensagemDeErro(erro)}
          </p>
          {aoTentarNovamente && (
            <Button variant="outline" onClick={aoTentarNovamente}>
              Tentar novamente
            </Button>
          )}
        </div>
      ) : (
        <div role="status" aria-live="polite" className="mt-6 flex flex-col items-center gap-3">
          <Skeleton className="h-2 w-40 rounded-full" />
          <p className="text-sm text-muted-foreground">Verificando sessão…</p>
        </div>
      )}
    </div>
  )
}
