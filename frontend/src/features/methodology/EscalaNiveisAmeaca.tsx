import type { NivelAmeaca } from './api'

/**
 * Escala de classes. A cor é semântica, mas nunca o único sinal: nome e número
 * da classe são sempre exibidos (acessibilidade).
 */
export function EscalaNiveisAmeaca({ niveis }: { niveis: NivelAmeaca[] }) {
  return (
    <ol className="grid gap-2 sm:grid-cols-2">
      {niveis.map((nivel) => (
        <li key={nivel.codigo} className="flex items-start gap-3 rounded-lg border bg-background/40 p-3">
          <span aria-hidden className="mt-0.5 h-10 w-1.5 shrink-0 rounded-full" style={{ backgroundColor: nivel.cor }} />
          <div className="min-w-0">
            <p className="flex items-baseline gap-2">
              <span className="font-mono text-xs text-muted-foreground">{String(nivel.ordem).padStart(2, '0')}</span>
              <span className="font-semibold">{nivel.nome}</span>
            </p>
            <p className="text-sm text-muted-foreground">{nivel.descricao}</p>
          </div>
        </li>
      ))}
    </ol>
  )
}
