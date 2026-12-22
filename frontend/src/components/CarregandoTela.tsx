import { useEffect, useState } from 'react'

import { MarcaKarter } from '@/components/MarcaKarter'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { mensagemDeErro } from '@/lib/http'

const ATRASO_AVISO_SERVIDOR_MS = 3_000
const MENSAGEM_INICIANDO_SERVIDOR =
  'Iniciando o servidor… no primeiro acesso isso pode levar até 50 segundos.'

interface Props {
  erro?: unknown
  aoTentarNovamente?: () => void
}

/**
 * Tela de espera exibida enquanto a sessão inicial é verificada, evitando
 * piscar a tela de login para usuários já autenticados.
 */
export function CarregandoTela({ erro, aoTentarNovamente }: Props) {
  const [demorando, setDemorando] = useState(false)

  useEffect(() => {
    if (erro) {
      return
    }
    const timer = setTimeout(() => setDemorando(true), ATRASO_AVISO_SERVIDOR_MS)
    return () => {
      clearTimeout(timer)
      setDemorando(false)
    }
  }, [erro])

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
          {demorando && (
            <p className="max-w-xs text-xs text-muted-foreground">{MENSAGEM_INICIANDO_SERVIDOR}</p>
          )}
        </div>
      )}
    </div>
  )
}
