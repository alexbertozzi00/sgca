import { Plus } from 'lucide-react'
import { Link } from 'react-router'

import { Button } from '@/components/ui/button'
import { formatarDataHora } from '@/lib/utils'

import { useAmeacas } from './api'

/** Central de ameaças (versão mínima; busca, filtros e paginação na fase 4). */
export function AmeacasPage() {
  const ameacas = useAmeacas()

  return (
    <div className="grid gap-6">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="font-mono text-xs tracking-widest text-primary">CENTRAL</p>
          <h1 className="text-2xl font-semibold">Ameaças</h1>
        </div>
        <Button asChild>
          <Link to="/ameacas/nova">
            <Plus /> Nova ameaça
          </Link>
        </Button>
      </header>

      {ameacas.isPending && <p className="text-sm text-muted-foreground">Carregando ameaças…</p>}
      {ameacas.isError && <p className="text-sm text-destructive">Não foi possível carregar as ameaças.</p>}
      {ameacas.data?.length === 0 && (
        <p className="rounded-lg border border-dashed p-8 text-center text-sm text-muted-foreground">
          Nenhuma ameaça registrada. Comece pelo cadastro de uma nova ameaça.
        </p>
      )}
      {ameacas.data && ameacas.data.length > 0 && (
        <ul className="grid gap-2">
          {ameacas.data.map((ameaca) => (
            <li key={ameaca.id}>
              <Link
                to={`/ameacas/${ameaca.id}`}
                className="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1 rounded-lg border bg-card px-4 py-3 transition-colors hover:border-primary/60 hover:bg-accent"
              >
                <span className="font-medium">{ameaca.titulo}</span>
                <span className="text-xs text-muted-foreground">
                  {ameaca.sistemaReferencia && <>{ameaca.sistemaReferencia} · </>}
                  {formatarDataHora(ameaca.criadoEm)}
                </span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
