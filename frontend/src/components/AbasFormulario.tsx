import { ChevronLeft, ChevronRight } from 'lucide-react'
import { type ReactNode, useRef } from 'react'
import { Link } from 'react-router'

import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'

export type AbaFormulario = {
  valor: string
  rotulo: ReactNode
  conteudo: ReactNode
  desabilitada?: boolean
}

type Props = {
  abas: AbaFormulario[]
  aba: string
  onAbaChange: (aba: string) => void
  rotuloAbas: string
  /** Mensagem entre as abas e o rodapé (ex.: erro ao salvar). */
  aviso?: ReactNode
  cancelarPara: string
  rotuloConfirmar: string
  confirmarDesabilitado: boolean
}

/**
 * Seções de um formulário em abas, com Anterior/Próxima no rodapé. O botão de envio (submit do form que
 * envolve o componente) fica sempre disponível e ganha destaque na última aba.
 */
export function AbasFormulario({
  abas,
  aba,
  onAbaChange,
  rotuloAbas,
  aviso,
  cancelarPara,
  rotuloConfirmar,
  confirmarDesabilitado,
}: Props) {
  const listaAbas = useRef<HTMLDivElement>(null)
  const indice = abas.findIndex((a) => a.valor === aba)
  const anterior = abas[indice - 1]
  const proxima = abas[indice + 1]

  /** Troca pelos botões do rodapé, trazendo o início da seção de volta à vista. */
  function irPara(destino: AbaFormulario) {
    onAbaChange(destino.valor)
    listaAbas.current?.scrollIntoView?.({ block: 'nearest', behavior: 'smooth' })
  }

  return (
    <>
      <Tabs value={aba} onValueChange={onAbaChange}>
        <TabsList ref={listaAbas} aria-label={rotuloAbas}>
          {abas.map((a) => (
            <TabsTrigger key={a.valor} value={a.valor} disabled={a.desabilitada}>
              {a.rotulo}
            </TabsTrigger>
          ))}
        </TabsList>
        {abas.map((a) => (
          <TabsContent key={a.valor} value={a.valor}>
            {a.conteudo}
          </TabsContent>
        ))}
      </Tabs>

      {aviso}

      <div className="flex flex-wrap items-center gap-2">
        {anterior && (
          <Button type="button" variant="outline" onClick={() => irPara(anterior)}>
            <ChevronLeft />
            Anterior
          </Button>
        )}
        <div className="ml-auto flex flex-wrap justify-end gap-2">
          <Button variant="ghost" asChild>
            <Link to={cancelarPara}>Cancelar</Link>
          </Button>
          {proxima && (
            <Button type="button" disabled={proxima.desabilitada} onClick={() => irPara(proxima)}>
              Próxima
              <ChevronRight />
            </Button>
          )}
          <Button type="submit" variant={proxima ? 'outline' : 'default'} disabled={confirmarDesabilitado}>
            {rotuloConfirmar}
          </Button>
        </div>
      </div>
    </>
  )
}

/** Indicador de progresso ao lado do nome da aba (ex.: 5/8). */
export function ContadorAba({ valor, total }: { valor: number; total: number }) {
  return (
    <span className="font-mono text-xs text-muted-foreground">
      {valor}/{total}
    </span>
  )
}
