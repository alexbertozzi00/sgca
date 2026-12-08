import { Check, Copy, KeyRound, ShieldAlert, Trash2, TriangleAlert } from 'lucide-react'
import { type FormEvent, useState } from 'react'

import { Alert, AlertDescription } from '@/components/ui/alert'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { formatarDataHora } from '@/lib/utils'

import {
  type TokenAcesso,
  type TokenAcessoCriado,
  useCriarTokenAcesso,
  useRevogarTokenAcesso,
  useTokensAcesso,
} from './api'

/** Endereço do servidor MCP: a mesma origem do frontend (o proxy do Vite, em dev, encaminha /mcp ao backend). */
function urlMcp(): string {
  return `${window.location.origin}/mcp`
}

function comandoClaudeCode(token: string): string {
  return `claude mcp add --transport http sgca ${urlMcp()} --header "Authorization: Bearer ${token}"`
}

/** Gestão dos tokens pessoais com que agentes de IA (Claude Code e outros clientes MCP) acessam o SGCA. */
export function AcessoPorIaPage() {
  const tokens = useTokensAcesso()
  const [criado, setCriado] = useState<TokenAcessoCriado | null>(null)

  return (
    <div className="grid max-w-3xl gap-6">
      <header className="grid gap-2">
        <p className="font-mono text-xs tracking-widest text-primary">CONTA</p>
        <h1 className="text-2xl font-semibold">Acesso por IA</h1>
        <p className="text-sm text-muted-foreground">
          Tokens pessoais conectam o Claude Code e outros clientes MCP ao SGCA. Com um token, o agente consulta a
          metodologia e registra ameaças em seu nome; as avaliações aparecem com o selo “Agente de IA”.
        </p>
      </header>

      {criado ? <TokenCriado criado={criado} onConcluir={() => setCriado(null)} /> : <NovoToken onCriado={setCriado} />}

      <section aria-labelledby="titulo-tokens" className="grid gap-3">
        <h2 id="titulo-tokens" className="text-lg font-semibold">
          Tokens
        </h2>
        {tokens.isPending && <p className="text-sm text-muted-foreground">Carregando tokens…</p>}
        {tokens.isError && <p className="text-sm text-destructive">Não foi possível carregar os tokens.</p>}
        {tokens.data?.length === 0 && (
          <p className="rounded-lg border border-dashed p-8 text-center text-sm text-muted-foreground">
            Nenhum token criado. Crie um para conectar o Claude Code (ou outro cliente MCP) e deixar o agente
            classificar e registrar ameaças por você.
          </p>
        )}
        {tokens.data && tokens.data.length > 0 && (
          <ul className="grid gap-2">
            {tokens.data.map((token) => (
              <ItemToken key={token.id} token={token} />
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}

function NovoToken({ onCriado }: { onCriado: (criado: TokenAcessoCriado) => void }) {
  const criar = useCriarTokenAcesso()
  const [nome, setNome] = useState('')

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const limpo = nome.trim()
    if (!limpo) return
    criar.mutate(limpo, {
      onSuccess: (criado) => {
        setNome('')
        onCriado(criado)
      },
    })
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Novo token</CardTitle>
        <CardDescription>
          Dê um nome que identifique onde ele será usado. Tokens não expiram: revogue os que não usar mais.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="grid gap-3">
          <div className="grid gap-2">
            <Label htmlFor="nome-token">Nome do token</Label>
            <div className="flex flex-wrap gap-2">
              <Input
                id="nome-token"
                className="min-w-0 flex-1"
                maxLength={80}
                placeholder="Ex.: Claude Code no notebook"
                value={nome}
                onChange={(e) => setNome(e.target.value)}
              />
              <Button type="submit" disabled={!nome.trim() || criar.isPending}>
                <KeyRound /> Criar token
              </Button>
            </div>
          </div>
          {criar.isError && (
            <Alert variant="destructive">
              <ShieldAlert />
              <AlertDescription>Não foi possível criar o token: {criar.error.message}</AlertDescription>
            </Alert>
          )}
        </form>
      </CardContent>
    </Card>
  )
}

/** O token em claro, exibido só aqui (o backend não o guarda), com o comando pronto para o Claude Code. */
function TokenCriado({ criado, onConcluir }: { criado: TokenAcessoCriado; onConcluir: () => void }) {
  const comando = comandoClaudeCode(criado.token)

  return (
    <Card className="border-primary/60 bg-primary/5">
      <CardHeader>
        <CardTitle>Token “{criado.nome}” criado</CardTitle>
      </CardHeader>
      <CardContent className="grid gap-4">
        <Alert>
          <TriangleAlert />
          <AlertDescription>
            Copie o token agora: ele não será exibido novamente. Guarde-o como uma senha.
          </AlertDescription>
        </Alert>
        <TextoCopiavel rotulo="Token" acao="Copiar token" texto={criado.token} />
        <TextoCopiavel rotulo="Comando para o Claude Code" acao="Copiar comando" texto={comando} />
        <p className="text-xs text-muted-foreground">
          Servidor MCP: <code className="font-mono">{urlMcp()}</code>. Sem <code className="font-mono">--scope</code>,
          o servidor fica só no projeto atual; <code className="font-mono">--scope user</code> o disponibiliza em todos.
        </p>
        <div>
          <Button variant="outline" onClick={onConcluir}>
            Concluído
          </Button>
        </div>
      </CardContent>
    </Card>
  )
}

function TextoCopiavel({ rotulo, acao, texto }: { rotulo: string; acao: string; texto: string }) {
  const [copiado, setCopiado] = useState(false)

  async function copiar() {
    try {
      await navigator.clipboard.writeText(texto)
      setCopiado(true)
    } catch {
      // Sem acesso à área de transferência: o texto continua selecionável.
    }
  }

  return (
    <div className="grid gap-1.5">
      <p className="text-xs text-muted-foreground">{rotulo}</p>
      <div className="flex items-start gap-2">
        <code
          aria-label={rotulo}
          className="min-w-0 flex-1 rounded-md border bg-background px-3 py-2 font-mono text-xs break-all select-all"
        >
          {texto}
        </code>
        <Button type="button" variant="outline" size="icon" aria-label={acao} title={acao} onClick={copiar}>
          {copiado ? <Check /> : <Copy />}
        </Button>
      </div>
    </div>
  )
}

function ItemToken({ token }: { token: TokenAcesso }) {
  const revogar = useRevogarTokenAcesso()

  return (
    <li className="grid gap-1 rounded-lg border bg-card px-4 py-3">
      <div className="flex flex-wrap items-center gap-x-4 gap-y-1">
        <div className="grid min-w-0 flex-1 gap-0.5">
          <span className="font-medium">{token.nome}</span>
          <span className="text-xs text-muted-foreground">
            <code className="font-mono">{token.prefixo}…</code> · Criado em {formatarDataHora(token.criadoEm)} ·{' '}
            {token.ultimoUsoEm ? `Último uso em ${formatarDataHora(token.ultimoUsoEm)}` : 'Nunca usado'}
          </span>
        </div>
        <AlertDialog>
          <AlertDialogTrigger asChild>
            <Button
              variant="ghost"
              size="sm"
              className="text-destructive hover:text-destructive"
              disabled={revogar.isPending}
            >
              <Trash2 /> Revogar
            </Button>
          </AlertDialogTrigger>
          <AlertDialogContent>
            <AlertDialogTitle>Revogar “{token.nome}”?</AlertDialogTitle>
            <AlertDialogDescription>
              Agentes que usam este token perdem o acesso na hora. As avaliações já registradas com ele continuam, sem a
              indicação do token. Essa ação não pode ser desfeita.
            </AlertDialogDescription>
            <AlertDialogFooter>
              <AlertDialogCancel>Cancelar</AlertDialogCancel>
              <AlertDialogAction onClick={() => revogar.mutate(token.id)}>Revogar</AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
      </div>
      {revogar.isError && (
        <p className="text-xs text-destructive">Não foi possível revogar o token: {revogar.error.message}</p>
      )}
    </li>
  )
}
