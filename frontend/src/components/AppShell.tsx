import { Plus } from 'lucide-react'
import { Link, Outlet, useMatch } from 'react-router'

import { MenuUsuario } from '@/components/MenuUsuario'
import { NavPrincipal } from '@/components/NavPrincipal'
import { Button } from '@/components/ui/button'

export function AppShell() {
  const naNovaAmeaca = useMatch('/ameacas/nova') !== null

  return (
    <div className="min-h-svh">
      <header className="sticky top-0 z-20 border-b bg-card/80 backdrop-blur supports-[backdrop-filter]:bg-card/60">
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-4 px-4">
          <div className="flex items-center gap-6 self-stretch">
            <Link
              to="/ameacas"
              aria-label="SGCA — início"
              title="Sistema Geral de Classificação de Ameaças"
              className="flex items-center gap-2 font-mono text-sm font-semibold tracking-[0.3em] text-primary"
            >
              <img src="/favicon.svg" alt="" className="size-7 rounded-md" />
              SGCA
            </Link>
            <NavPrincipal />
          </div>
          <div className="flex items-center gap-3">
            {!naNovaAmeaca && (
              <Button size="sm" asChild>
                <Link to="/ameacas/nova" aria-label="Nova ameaça">
                  <Plus /> <span className="hidden sm:inline">Nova ameaça</span>
                </Link>
              </Button>
            )}
            <MenuUsuario />
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-6">
        <Outlet />
      </main>
    </div>
  )
}
