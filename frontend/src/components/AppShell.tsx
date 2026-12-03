import { LogOut } from 'lucide-react'
import { Outlet, useNavigate } from 'react-router'

import { Button } from '@/components/ui/button'
import { useCurrentUser, useLogout } from '@/features/auth/hooks'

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
          <div className="flex items-baseline gap-3">
            <span className="font-mono text-sm font-semibold tracking-[0.3em] text-primary">SGCA</span>
            <span className="hidden text-sm text-muted-foreground sm:inline">
              Sistema Geral de Classificação de Ameaças
            </span>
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
