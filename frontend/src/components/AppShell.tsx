import { LogOut } from 'lucide-react'
import { NavLink, Outlet, useNavigate } from 'react-router'

import { Button } from '@/components/ui/button'
import { useCurrentUser, useLogout } from '@/features/auth/hooks'
import { cn } from '@/lib/utils'

export function AppShell() {
  const { data: user } = useCurrentUser()
  const logoutMutation = useLogout()
  const navigate = useNavigate()

  function handleLogout() {
    logoutMutation.mutate(undefined, { onSettled: () => navigate('/login', { replace: true }) })
  }

  return (
    <div className="min-h-svh">
      <header className="border-b bg-card/60">
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-4 px-4">
          <div className="flex items-center gap-6">
            <span className="font-mono text-sm font-semibold tracking-[0.3em] text-primary" title="Sistema Geral de Classificação de Ameaças">
              SGCA
            </span>
            <nav aria-label="Principal" className="flex gap-1">
              {[
                { para: '/ameacas', rotulo: 'Ameaças' },
                { para: '/metodologias', rotulo: 'Metodologias' },
              ].map(({ para, rotulo }) => (
                <NavLink
                  key={para}
                  to={para}
                  className={({ isActive }) =>
                    cn(
                      'rounded-md px-2.5 py-1.5 text-sm text-muted-foreground transition-colors hover:text-foreground',
                      isActive && 'bg-accent text-foreground',
                    )
                  }
                >
                  {rotulo}
                </NavLink>
              ))}
            </nav>
          </div>
          <div className="flex items-center gap-2">
            <span className="text-sm text-muted-foreground">{user?.nomeExibicao ?? user?.login}</span>
            <Button variant="ghost" size="icon" onClick={handleLogout} aria-label="Sair" title="Sair">
              <LogOut />
            </Button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-6">
        <Outlet />
      </main>
    </div>
  )
}
