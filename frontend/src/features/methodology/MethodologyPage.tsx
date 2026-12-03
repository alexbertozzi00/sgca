import { Navigate, NavLink, useParams } from 'react-router'

import { cn } from '@/lib/utils'

import { DetalheMetodologia } from './DetalheMetodologia'
import { useMetodologia, useMetodologias } from './api'

export function MethodologyPage() {
  const { codigo } = useParams()
  const lista = useMetodologias()
  const detalhe = useMetodologia(codigo)

  if (lista.isPending) return <p className="text-sm text-muted-foreground">Carregando metodologias…</p>
  if (lista.isError) return <p className="text-sm text-destructive">Não foi possível carregar as metodologias.</p>
  if (lista.data.length === 0) return <p className="text-sm text-muted-foreground">Nenhuma metodologia disponível.</p>
  if (!codigo) return <Navigate to={`/metodologias/${lista.data[0].codigo}`} replace />

  return (
    <div className="grid gap-6">
      <nav aria-label="Metodologias" className="flex flex-wrap gap-2">
        {lista.data.map((m) => (
          <NavLink
            key={m.codigo}
            to={`/metodologias/${m.codigo}`}
            className={({ isActive }) =>
              cn(
                'rounded-md border px-3 py-1.5 text-sm transition-colors hover:bg-accent',
                isActive && 'border-primary text-primary',
              )
            }
          >
            {m.nome} <span className="font-mono text-xs text-muted-foreground">v{m.versaoAtual}</span>
          </NavLink>
        ))}
      </nav>

      {detalhe.isPending && <p className="text-sm text-muted-foreground">Carregando metodologia…</p>}
      {detalhe.isError && <p className="text-sm text-destructive">Metodologia não encontrada.</p>}
      {detalhe.data && <DetalheMetodologia metodologia={detalhe.data} />}
    </div>
  )
}
