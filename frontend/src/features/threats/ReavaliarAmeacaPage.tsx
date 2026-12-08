import { ShieldAlert } from 'lucide-react'
import { type FormEvent, type ReactNode, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'

import { AbasFormulario } from '@/components/AbasFormulario'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Label } from '@/components/ui/label'
import { NativeSelect } from '@/components/ui/native-select'
import { ApiError } from '@/lib/api'

import { abasDaAvaliacao } from '../assessments/abasAvaliacao'
import { PreviaAvaliacao } from '../assessments/PreviaAvaliacao'
import { avaliacaoValida, paraNovaAvaliacao, rascunhoDaAvaliacao } from '../assessments/rascunho'
import { type Metodologia, useMetodologia, useMetodologias } from '../methodology/api'
import { type Ameaca, useAmeaca, useReavaliarAmeaca } from './api'

/** Nova avaliação de uma ameaça existente, partindo da avaliação atual. A anterior fica no histórico. */
export function ReavaliarAmeacaPage() {
  const { id } = useParams()
  const ameaca = useAmeaca(id)
  const metodologias = useMetodologias()
  const [codigoEscolhido, setCodigoEscolhido] = useState<string>()
  const atual = ameaca.data?.avaliacaoAtual
  const codigoMetodologia =
    codigoEscolhido ??
    metodologias.data?.find((m) => m.codigo === atual?.metodologia)?.codigo ??
    metodologias.data?.[0]?.codigo
  const metodologia = useMetodologia(codigoMetodologia)

  if (ameaca.isPending || metodologias.isPending) {
    return <p className="text-sm text-muted-foreground">Carregando ameaça…</p>
  }
  if (ameaca.isError) {
    const naoEncontrada = ameaca.error instanceof ApiError && ameaca.error.status === 404
    return (
      <p className="text-sm text-destructive">
        {naoEncontrada ? 'Ameaça não encontrada.' : 'Não foi possível carregar a ameaça.'}
      </p>
    )
  }
  if (metodologias.isError || metodologias.data.length === 0) {
    return <p className="text-sm text-destructive">Nenhuma metodologia disponível para avaliação.</p>
  }
  if (ameaca.data.arquivadoEm) {
    return <p className="text-sm text-muted-foreground">Ameaça arquivada: restaure-a no dossiê antes de reavaliá-la.</p>
  }

  const seletor = (
    <div className="grid max-w-sm gap-2">
      <Label htmlFor="metodologia">Metodologia</Label>
      <NativeSelect id="metodologia" value={codigoMetodologia} onChange={(e) => setCodigoEscolhido(e.target.value)}>
        {metodologias.data.map((m) => (
          <option key={m.codigo} value={m.codigo}>
            {m.nome} · v{m.versaoAtual}
          </option>
        ))}
      </NativeSelect>
    </div>
  )

  if (metodologia.isError) return <p className="text-sm text-destructive">Não foi possível carregar a metodologia.</p>
  if (!metodologia.data) return <p className="text-sm text-muted-foreground">Carregando metodologia…</p>

  // Remonta ao trocar de metodologia: o rascunho recomeça a partir do que a nova versão aceita.
  return (
    <FormularioReavaliacao key={metodologia.data.codigo} ameaca={ameaca.data} metodologia={metodologia.data} seletor={seletor} />
  )
}

function FormularioReavaliacao({
  ameaca,
  metodologia,
  seletor,
}: {
  ameaca: Ameaca
  metodologia: Metodologia
  seletor: ReactNode
}) {
  const navigate = useNavigate()
  const reavaliar = useReavaliarAmeaca(ameaca.id)
  const [rascunho, setRascunho] = useState(() => rascunhoDaAvaliacao(metodologia, ameaca.avaliacaoAtual))
  const [aba, setAba] = useState('classificacoes')
  const [tentouEnviar, setTentouEnviar] = useState(false)
  const dossie = `/ameacas/${ameaca.id}`
  const aproveitouAnterior = ameaca.avaliacaoAtual?.metodologia === metodologia.codigo

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setTentouEnviar(true)
    if (!avaliacaoValida(metodologia, rascunho)) {
      setAba('classificacoes')
      return
    }
    reavaliar.mutate(paraNovaAvaliacao(metodologia, rascunho), { onSuccess: () => navigate(dossie) })
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_22rem] lg:items-start">
      <div className="grid gap-6">
        <header className="grid gap-2">
          <Link to={dossie} className="text-sm text-muted-foreground hover:text-foreground">
            ← Dossiê
          </Link>
          <p className="font-mono text-xs tracking-widest text-primary">REAVALIAÇÃO</p>
          <h1 className="text-2xl font-semibold">{ameaca.titulo}</h1>
          <p className="text-sm text-muted-foreground">
            {aproveitouAnterior
              ? 'Preenchida com a avaliação atual como ponto de partida. Ao confirmar, ela vira a nova avaliação atual e a anterior fica no histórico.'
              : 'Metodologia diferente da avaliação atual: comece do zero. A avaliação anterior fica no histórico.'}
          </p>
        </header>

        {seletor}

        <AbasFormulario
          rotuloAbas="Seções da avaliação"
          aba={aba}
          onAbaChange={setAba}
          abas={abasDaAvaliacao(metodologia, rascunho, setRascunho, tentouEnviar)}
          aviso={
            reavaliar.isError && (
              <Alert variant="destructive">
                <ShieldAlert />
                <AlertDescription>Não foi possível salvar: {reavaliar.error.message}</AlertDescription>
              </Alert>
            )
          }
          cancelarPara={dossie}
          rotuloConfirmar={reavaliar.isPending ? 'Salvando…' : 'Confirmar reavaliação'}
          confirmarDesabilitado={reavaliar.isPending}
        />
      </div>

      <PreviaAvaliacao metodologia={metodologia} rascunho={rascunho} />
    </form>
  )
}
