import { Check, ChevronLeft, ChevronRight } from 'lucide-react'
import { type ReactNode, useLayoutEffect, useRef, useState } from 'react'
import { Link } from 'react-router'

import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { cn } from '@/lib/utils'

export type AbaFormulario = {
  valor: string
  rotulo: ReactNode
  conteudo: ReactNode
  desabilitada?: boolean
  /** Concluída ganha ✓ no marcador; erro sinaliza pendência que impede o envio. */
  estado?: 'concluida' | 'erro'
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
 * Seções de um formulário em etapas (stepper fixo no topo ao rolar), com Anterior/Próxima no rodapé. O botão de envio (submit do form que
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
  const raiz = useRef<HTMLDivElement>(null)
  const listaAbas = useRef<HTMLDivElement>(null)
  // Posição do indicador deslizante sob a etapa ativa; só anima depois da primeira medição.
  const [indicador, setIndicador] = useState<{ left: number; width: number; animar: boolean } | null>(null)
  // Sentido da última troca: a nova seção entra pelo lado para onde se avançou. Nulo na montagem.
  const [sentido, setSentido] = useState<'frente' | 'tras' | null>(null)
  const indice = abas.findIndex((a) => a.valor === aba)
  const anterior = abas[indice - 1]
  const proxima = abas[indice + 1]

  function trocarAba(valor: string) {
    setSentido(abas.findIndex((a) => a.valor === valor) > indice ? 'frente' : 'tras')
    onAbaChange(valor)
  }

  /** Troca pelos botões do rodapé; se o início da seção ficou para trás na rolagem, volta até ele. */
  function irPara(destino: AbaFormulario) {
    trocarAba(destino.valor)
    // 56px = altura do cabeçalho fixo do AppShell (h-14), que cobre o topo da página.
    if (raiz.current && raiz.current.getBoundingClientRect().top < 56) {
      raiz.current.scrollIntoView?.({ block: 'start', behavior: 'smooth' })
    }
  }

  // Mede a etapa ativa a cada render (contadores mudam a largura) e quando a lista é redimensionada.
  useLayoutEffect(() => {
    function medir() {
      const ativa = listaAbas.current?.querySelector<HTMLElement>('[role="tab"][data-state="active"]')
      if (!ativa) return
      const { offsetLeft: left, offsetWidth: width } = ativa
      setIndicador((atual) =>
        atual?.left === left && atual.width === width ? atual : { left, width, animar: atual !== null },
      )
    }
    medir()
    if (typeof ResizeObserver === 'undefined' || !listaAbas.current) return
    const observador = new ResizeObserver(medir)
    observador.observe(listaAbas.current)
    return () => observador.disconnect()
  })

  return (
    <>
      <Tabs ref={raiz} value={aba} onValueChange={trocarAba} className="scroll-mt-18">
        <TabsList
          ref={listaAbas}
          aria-label={rotuloAbas}
          className="sticky top-14 z-10 h-auto gap-0 bg-card/90 px-2 py-1.5 backdrop-blur"
        >
          {abas.map((a, i) => (
            <Etapa
              key={a.valor}
              aba={a}
              numero={i + 1}
              atual={i === indice}
              ultima={i === abas.length - 1}
              trilhaCheia={i < indice}
            />
          ))}
          {indicador && (
            <span
              aria-hidden
              className={cn(
                'pointer-events-none absolute bottom-0 h-0.5 rounded-full bg-primary',
                indicador.animar && 'transition-[left,width] duration-300 ease-out motion-reduce:transition-none',
              )}
              style={{ left: indicador.left, width: indicador.width }}
            />
          )}
        </TabsList>
        {abas.map((a) => (
          <TabsContent
            key={a.valor}
            value={a.valor}
            className={
              sentido === null
                ? undefined
                : `animate-in fade-in duration-200 ease-out motion-reduce:animate-none ${
                    sentido === 'frente' ? 'slide-in-from-right-6' : 'slide-in-from-left-6'
                  }`
            }
          >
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

type PropsEtapa = { aba: AbaFormulario; numero: number; atual: boolean; ultima: boolean; trilhaCheia: boolean }

/** Uma etapa do stepper: marcador (número, ✓ ou !), rótulo e a trilha até a próxima etapa. */
function Etapa({ aba, numero, atual, ultima, trilhaCheia }: PropsEtapa) {
  const { estado } = aba
  return (
    <>
      <TabsTrigger
        value={aba.valor}
        disabled={aba.desabilitada}
        className="group h-10 flex-none px-2 data-[state=active]:bg-transparent"
      >
        <span
          aria-hidden
          className={cn(
            'grid size-6 shrink-0 place-items-center rounded-full border font-mono text-xs transition-colors',
            estado === 'erro'
              ? 'border-destructive text-destructive'
              : atual
                ? 'border-primary bg-primary text-primary-foreground'
                : estado === 'concluida'
                  ? 'border-primary/60 bg-primary/15 text-primary'
                  : 'border-border text-muted-foreground',
          )}
        >
          {estado === 'erro' ? '!' : estado === 'concluida' && !atual ? <Check className="size-3.5" /> : numero}
        </span>
        {aba.rotulo}
        {estado && <span className="sr-only">{estado === 'erro' ? '(pendente)' : '(concluída)'}</span>}
      </TabsTrigger>
      {!ultima && (
        <span aria-hidden className="mx-1 h-px min-w-4 flex-1 overflow-hidden bg-border">
          <span
            className={cn(
              'block h-full origin-left bg-primary transition-transform duration-300 ease-out motion-reduce:transition-none',
              trilhaCheia ? 'scale-x-100' : 'scale-x-0',
            )}
          />
        </span>
      )}
    </>
  )
}
