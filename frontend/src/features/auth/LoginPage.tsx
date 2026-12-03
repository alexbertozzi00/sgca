import { ShieldAlert } from 'lucide-react'
import { type FormEvent, useState } from 'react'
import { Navigate } from 'react-router'

import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { ApiError } from '@/lib/api'

import { useCurrentUser, useLogin } from './hooks'

export function LoginPage() {
  const { data: user } = useCurrentUser()
  const loginMutation = useLogin()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')

  if (user) return <Navigate to="/" replace />

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    loginMutation.mutate({ username, password })
  }

  const error = loginMutation.error
  const errorMessage =
    error instanceof ApiError && error.status === 401
      ? 'Usuário ou senha inválidos.'
      : error
        ? 'Não foi possível entrar. Tente novamente.'
        : null

  return (
    <main className="grid min-h-svh place-items-center px-4">
      <Card className="w-full max-w-sm">
        <CardHeader>
          <p className="font-mono text-xs tracking-[0.3em] text-primary">SGCA</p>
          <CardTitle className="text-xl">Acesso restrito</CardTitle>
          <CardDescription>Sistema Geral de Classificação de Ameaças</CardDescription>
        </CardHeader>
        <CardContent>
          <form className="grid gap-4" onSubmit={handleSubmit} noValidate>
            <div className="grid gap-2">
              <Label htmlFor="username">Usuário</Label>
              <Input
                id="username"
                name="username"
                autoComplete="username"
                autoFocus
                required
                value={username}
                onChange={(e) => setUsername(e.target.value)}
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="password">Senha</Label>
              <Input
                id="password"
                name="password"
                type="password"
                autoComplete="current-password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>
            {errorMessage && (
              <Alert variant="destructive">
                <ShieldAlert />
                <AlertDescription>{errorMessage}</AlertDescription>
              </Alert>
            )}
            <Button type="submit" disabled={loginMutation.isPending || !username || !password}>
              {loginMutation.isPending ? 'Verificando…' : 'Entrar'}
            </Button>
          </form>
        </CardContent>
      </Card>
    </main>
  )
}
