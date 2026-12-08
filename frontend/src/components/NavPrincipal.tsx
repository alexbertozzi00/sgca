import { BookOpen, ShieldAlert } from 'lucide-react'
import { useLayoutEffect, useRef, useState } from 'react'
import { NavLink } from 'react-router'

import { cn } from '@/lib/utils'

const itens = [
  { para: '/ameacas', rotulo: 'Ameaças', Icone: ShieldAlert },
  { para: '/metodologias', rotulo: 'Metodologias', Icone: BookOpen },
]

/** Navegação principal do cabeçalho, com indicador deslizante colado à borda inferior sob a seção ativa. */
export function NavPrincipal() {
  const nav = useRef<HTMLElement>(null)
  // Posição do indicador sob o link ativo; só anima depois da primeira medição. Nulo quando nenhum item está ativo.
  const [indicador, setIndicador] = useState<{ left: number; width: number; animar: boolean } | null>(null)

  // Mede o link ativo a cada render (troca de rota) e quando a navegação é redimensionada.
  useLayoutEffect(() => {
    function medir() {
      const ativo = nav.current?.querySelector<HTMLElement>('a[aria-current="page"]')
      if (!ativo) {
        setIndicador((atual) => (atual === null ? atual : null))
        return
      }
      const { offsetLeft: left, offsetWidth: width } = ativo
      setIndicador((atual) =>
        atual?.left === left && atual.width === width ? atual : { left, width, animar: atual !== null },
      )
    }
    medir()
    if (typeof ResizeObserver === 'undefined' || !nav.current) return
    const observador = new ResizeObserver(medir)
    observador.observe(nav.current)
    return () => observador.disconnect()
  })

  return (
    <nav ref={nav} aria-label="Principal" className="relative flex items-stretch gap-1 self-stretch">
      {itens.map(({ para, rotulo, Icone }) => (
        <NavLink
          key={para}
          to={para}
          className={({ isActive }) =>
            cn(
              'inline-flex items-center gap-2 rounded-md px-3 text-sm text-muted-foreground transition-colors outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50',
              isActive && 'text-foreground',
            )
          }
        >
          <Icone aria-hidden className="size-4" />
          {rotulo}
        </NavLink>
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
    </nav>
  )
}
