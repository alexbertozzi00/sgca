import { cn } from '@/lib/utils'

import type { NivelAmeaca } from '../methodology/api'

/**
 * Classe de ameaça com cor, número e nome (a cor nunca é o único sinal).
 * Sem nível, exibe explicitamente "Indeterminada".
 */
export function SeloNivel({ nivel, destaque = false }: { nivel: NivelAmeaca | undefined; destaque?: boolean }) {
  if (!nivel) {
    return (
      <span
        className={cn(
          'inline-flex items-center gap-2 rounded-md border border-dashed px-2.5 py-1 text-muted-foreground',
          destaque ? 'text-lg' : 'text-sm',
        )}
      >
        Indeterminada
      </span>
    )
  }
  return (
    <span
      className={cn(
        'inline-flex items-center gap-2 rounded-md border bg-background/40 py-1 pr-2.5 pl-1.5',
        destaque ? 'text-lg' : 'text-sm',
      )}
    >
      <span aria-hidden className={cn('w-1.5 rounded-full', destaque ? 'h-7' : 'h-5')} style={{ backgroundColor: nivel.cor }} />
      <span className="font-mono text-xs text-muted-foreground">{String(nivel.ordem).padStart(2, '0')}</span>
      <span className="font-semibold">{nivel.nome}</span>
    </span>
  )
}
