import { ShieldAlert } from 'lucide-react'
import { type FormEvent, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'

import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { ApiError } from '@/lib/api'

import { useMetodologia, useMetodologias } from '../methodology/api'
import { type Ameaca, useAmeaca, useEditarAmeaca } from './api'
import { CamposIdentificacao } from './CamposIdentificacao'
import { identificacaoDe, identificacaoValida, paraIdentificacao } from './identificacao'

/** Edição da identificação. Classificações e notas mudam só por reavaliação (o histórico é preservado). */
export function EditarAmeacaPage() {
  const { id } = useParams()
  const ameaca = useAmeaca(id)

  if (ameaca.isPending) return <p className="text-sm text-muted-foreground">Carregando ameaça…</p>
  if (ameaca.isError) {
    const naoEncontrada = ameaca.error instanceof ApiError && ameaca.error.status === 404
    return (
      <p className="text-sm text-destructive">
        {naoEncontrada ? 'Ameaça não encontrada.' : 'Não foi possível carregar a ameaça.'}
      </p>
    )
  }
  if (ameaca.data.arquivadoEm) {
    return <p className="text-sm text-muted-foreground">Ameaça arquivada: restaure-a no dossiê antes de editá-la.</p>
  }
  // Formulário só monta com os dados carregados, para iniciar o estado a partir deles.
  return <FormularioEdicao ameaca={ameaca.data} />
}

function FormularioEdicao({ ameaca }: { ameaca: Ameaca }) {
  const navigate = useNavigate()
  const editar = useEditarAmeaca(ameaca.id)
  // Domínios são globais: qualquer metodologia traz o mesmo catálogo.
  const metodologias = useMetodologias()
  const dominios = useMetodologia(metodologias.data?.[0]?.codigo).data?.dominios
  const [identificacao, setIdentificacao] = useState(() => identificacaoDe(ameaca))
  const [tentouEnviar, setTentouEnviar] = useState(false)
  const dossie = `/ameacas/${ameaca.id}`

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setTentouEnviar(true)
    if (!identificacaoValida(identificacao)) return
    editar.mutate(paraIdentificacao(identificacao), { onSuccess: () => navigate(dossie) })
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="grid max-w-3xl gap-6">
      <header>
        <Link to={dossie} className="text-sm text-muted-foreground hover:text-foreground">
          ← Dossiê
        </Link>
        <p className="mt-2 font-mono text-xs tracking-widest text-primary">EDIÇÃO</p>
        <h1 className="text-2xl font-semibold">Editar identificação</h1>
      </header>

      <Card>
        <CardHeader>
          <CardTitle>Identificação</CardTitle>
          <CardDescription>
            Para mudar classificações ou notas, use “Reavaliar” no dossiê: a avaliação anterior fica no histórico.
          </CardDescription>
        </CardHeader>
        <CardContent className="grid gap-4">
          <CamposIdentificacao
            valor={identificacao}
            onChange={setIdentificacao}
            dominiosDisponiveis={dominios}
            tentouEnviar={tentouEnviar}
          />
        </CardContent>
      </Card>

      {editar.isError && (
        <Alert variant="destructive">
          <ShieldAlert />
          <AlertDescription>Não foi possível salvar: {editar.error.message}</AlertDescription>
        </Alert>
      )}
      <div className="flex justify-end gap-2">
        <Button variant="ghost" asChild>
          <Link to={dossie}>Cancelar</Link>
        </Button>
        <Button type="submit" disabled={editar.isPending}>
          {editar.isPending ? 'Salvando…' : 'Salvar alterações'}
        </Button>
      </div>
    </form>
  )
}
