import { Navigate, Outlet } from 'react-router'

import { useCurrentUser } from './hooks'

export function RequireAuth() {
  const { data: user, isPending, isError } = useCurrentUser()

  if (isPending) {
    return <p className="p-6 text-sm text-muted-foreground">Verificando sessão…</p>
  }
  if (isError) {
    return <p className="p-6 text-sm text-destructive">Não foi possível contatar o servidor.</p>
  }
  if (!user) return <Navigate to="/login" replace />
  return <Outlet />
}
