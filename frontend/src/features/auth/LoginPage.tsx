import { Check, Lock, ShieldAlert, User } from 'lucide-react'
import { type FormEvent, useState } from 'react'
import { flushSync } from 'react-dom'
import { Navigate, useNavigate } from 'react-router'

import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { ApiError } from '@/lib/api'

import { useCurrentUser, useLogin } from './hooks'
import { RadarIlustrativo } from './RadarIlustrativo'

const ANO_ATUAL = new Date().getFullYear()

const estiloCampo =
  'h-10 border-zinc-200 bg-white pl-9 text-zinc-900 placeholder:text-zinc-400 focus-visible:border-zinc-400 focus-visible:ring-zinc-300/60'

export function LoginPage() {
  const { data: user } = useCurrentUser()
  const loginMutation = useLogin()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [mostrarSenha, setMostrarSenha] = useState(false)
  // Enquanto o login em curso anima a entrada, o redirecionamento automático fica suspenso.
  const [entrando, setEntrando] = useState(false)
  const navigate = useNavigate()

  if (user && !entrando) return <Navigate to="/" replace />

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setEntrando(true)
    loginMutation.mutate(
      { username, password },
      { onSuccess: animarEntrada, onError: () => setEntrando(false) },
    )
  }

  // Mostra "Acesso liberado" por um instante e troca de tela com a View Transitions API
  // (animações em index.css). Sem suporte ou com movimento reduzido, navega direto.
  function animarEntrada() {
    const irParaApp = () => navigate('/ameacas', { replace: true })
    const reduzirMovimento = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    if (reduzirMovimento || !document.startViewTransition) return irParaApp()
    setTimeout(() => document.startViewTransition(() => flushSync(irParaApp)), 200)
  }

  const liberado = entrando && loginMutation.isSuccess

  const error = loginMutation.error
  const errorMessage =
    error instanceof ApiError && error.status === 401
      ? 'Usuário ou senha inválidos.'
      : error
        ? 'Não foi possível entrar. Tente novamente.'
        : null

  return (
    <main
      className="relative min-h-svh bg-cover bg-center"
      style={{
        // A foto é opcional: sem public/login-bg.jpg, fica só o gradiente.
        backgroundImage:
          "url('/login-bg.jpg'), radial-gradient(ellipse at 30% 40%, oklch(0.3 0.04 230), oklch(0.12 0.012 250) 70%)",
      }}
    >
      <div className="absolute inset-0 bg-black/55" aria-hidden />

      <div className="relative mx-auto flex min-h-svh max-w-7xl flex-col px-6 py-8 sm:px-12 sm:py-11">
        <div className="flex items-center gap-4">
          <img src="/favicon.svg" alt="" className="size-14 rounded-xl shadow-lg" />
          <span className="font-mono text-2xl font-semibold tracking-[0.3em] text-white">SGCA</span>
        </div>

        <div className="flex flex-1 flex-col justify-center gap-12 py-12 lg:flex-row lg:items-center lg:justify-between">
          <section className="max-w-xl [view-transition-name:login-hero]">
            <h1 className="text-5xl leading-[1.05] font-bold tracking-tight text-white sm:text-6xl">
              Classifique Ameaças.
              <br />
              Decida com Clareza.
            </h1>
            <p className="mt-8 max-w-md text-lg leading-relaxed text-primary/80">
              Sistema Geral de Classificação de Ameaças: dossiês, metodologias versionadas e avaliações
              rastreáveis em um só lugar, com apoio de IA na análise.
            </p>
            <RadarIlustrativo className="mt-6 hidden w-96 lg:block" ativo={liberado} />
          </section>

          <div className="w-full max-w-sm [view-transition-name:login-card] lg:mt-24">
            <div className="rounded-xl bg-white p-8 text-zinc-900 shadow-2xl">
              <h2 className="text-xl font-semibold">Entrar</h2>
              <p className="mt-1 text-sm text-zinc-500">Use suas credenciais para acessar</p>

              <form className="mt-7 grid gap-5" onSubmit={handleSubmit} noValidate>
                <div className="grid gap-2">
                  <Label htmlFor="username" className="text-zinc-800">
                    Usuário
                  </Label>
                  <div className="relative">
                    <User className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-zinc-400" />
                    <Input
                      id="username"
                      name="username"
                      autoComplete="username"
                      autoFocus
                      required
                      placeholder="seu.usuario"
                      className={estiloCampo}
                      value={username}
                      onChange={(e) => setUsername(e.target.value)}
                    />
                  </div>
                </div>
                <div className="grid gap-2">
                  <Label htmlFor="password" className="text-zinc-800">
                    Senha
                  </Label>
                  <div className="relative">
                    <Lock className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-zinc-400" />
                    <Input
                      id="password"
                      name="password"
                      type={mostrarSenha ? 'text' : 'password'}
                      autoComplete="current-password"
                      required
                      placeholder="••••••••"
                      className={`${estiloCampo} pr-20`}
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                    />
                    <button
                      type="button"
                      onClick={() => setMostrarSenha((v) => !v)}
                      aria-label={mostrarSenha ? 'Ocultar senha' : 'Mostrar senha'}
                      className="absolute top-1/2 right-3 -translate-y-1/2 text-xs text-zinc-500 hover:text-zinc-800"
                    >
                      {mostrarSenha ? 'Ocultar' : 'Mostrar'}
                    </button>
                  </div>
                </div>
                {errorMessage && (
                  <Alert variant="destructive" className="border-red-200 bg-red-50 text-red-700">
                    <ShieldAlert />
                    <AlertDescription>{errorMessage}</AlertDescription>
                  </Alert>
                )}
                <Button
                  type="submit"
                  className={
                    liberado
                      ? 'mt-1 h-10 bg-emerald-600 text-white disabled:opacity-100'
                      : 'mt-1 h-10 bg-[oklch(0.22_0.02_250)] text-white hover:bg-[oklch(0.3_0.025_250)]'
                  }
                  disabled={loginMutation.isPending || liberado || !username || !password}
                >
                  {liberado ? (
                    <>
                      <Check /> Acesso liberado
                    </>
                  ) : loginMutation.isPending ? (
                    'Verificando…'
                  ) : (
                    'Entrar'
                  )}
                </Button>
              </form>
            </div>
            <p className="mt-8 text-center text-xs text-white/80">
              © {ANO_ATUAL} SGCA · Sistema Geral de Classificação de Ameaças
            </p>
          </div>
        </div>
      </div>
    </main>
  )
}
