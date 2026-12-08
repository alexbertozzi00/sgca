import { Bot } from 'lucide-react'

import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { cn } from '@/lib/utils'

const EXPLICACAO_AGENTE_IA =
  'Avaliação gravada diretamente por um agente de IA via MCP: confirmada na conversa com o agente, mas não ' +
  'revisada dentro do SGCA. Diferente de “Assistida por IA”, em que o operador revisa a sugestão da IA antes de salvar.'

/** Selo da origem AGENTE_IA (dossiê e central), com a dica que a distingue de "Assistida por IA". */
export function SeloAgenteIa({ className }: { className?: string }) {
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <button
          type="button"
          className={cn(
            'inline-flex items-center gap-1 rounded-md border border-primary/40 bg-primary/10 px-1.5 py-0.5 align-middle font-sans text-xs font-medium tracking-normal text-primary outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
            className,
          )}
        >
          <Bot className="size-3.5" aria-hidden />
          Agente de IA
        </button>
      </TooltipTrigger>
      <TooltipContent className="max-w-sm text-left">{EXPLICACAO_AGENTE_IA}</TooltipContent>
    </Tooltip>
  )
}
