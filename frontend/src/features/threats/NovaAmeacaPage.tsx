import { ShieldAlert } from 'lucide-react'
import { type FormEvent, useState } from 'react'
import { Link, useNavigate } from 'react-router'

import { AbasFormulario } from '@/components/AbasFormulario'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { NativeSelect } from '@/components/ui/native-select'

import { abasDaAvaliacao } from '../assessments/abasAvaliacao'
import { PreviaAvaliacao } from '../assessments/PreviaAvaliacao'
import { paraNovaAvaliacao, rascunhoVazio } from '../assessments/rascunho'
import { useMetodologia, useMetodologias } from '../methodology/api'
import { useCriarAmeaca } from './api'
import { CamposIdentificacao } from './CamposIdentificacao'
import { identificacaoValida, identificacaoVazia, paraIdentificacao } from './identificacao'

/** Cadastro manual: ameaça + primeira avaliação, salvas juntas. Seções em abas; a prévia fica sempre visível. */
export function NovaAmeacaPage() {
  const navigate = useNavigate()
  const metodologias = useMetodologias()
  const [codigoEscolhido, setCodigoEscolhido] = useState<string>()
  const codigoMetodologia = codigoEscolhido ?? metodologias.data?.[0]?.codigo
  const metodologia = useMetodologia(codigoMetodologia)
  const criar = useCriarAmeaca()

  const [identificacao, setIdentificacao] = useState(identificacaoVazia)
  const [rascunho, setRascunho] = useState(rascunhoVazio)
  const [tentouEnviar, setTentouEnviar] = useState(false)
  const [aba, setAba] = useState('identificacao')

  if (metodologias.isPending) return <p className="text-sm text-muted-foreground">Carregando metodologias…</p>
  if (metodologias.isError || metodologias.data.length === 0) {
    return <p className="text-sm text-destructive">Nenhuma metodologia disponível para avaliação.</p>
  }

  const catalogo = metodologia.data
  const identificacaoPendente = tentouEnviar && !identificacaoValida(identificacao)

  function trocarMetodologia(codigo: string) {
    setCodigoEscolhido(codigo)
    // Níveis e atributos são próprios de cada metodologia.
    setRascunho(rascunhoVazio())
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setTentouEnviar(true)
    if (!identificacaoValida(identificacao)) {
      setAba('identificacao')
      return
    }
    if (!catalogo) return
    criar.mutate(
      { ...paraIdentificacao(identificacao), avaliacao: paraNovaAvaliacao(catalogo, rascunho) },
      { onSuccess: (criada) => navigate(`/ameacas/${criada.id}`) },
    )
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_22rem] lg:items-start">
      <div className="grid gap-6">
        <header>
          <Link to="/ameacas" className="text-sm text-muted-foreground hover:text-foreground">
            ← Central de ameaças
          </Link>
          <p className="mt-2 font-mono text-xs tracking-widest text-primary">REGISTRO MANUAL</p>
          <h1 className="text-2xl font-semibold">Nova ameaça</h1>
        </header>

        <AbasFormulario
          rotuloAbas="Seções do registro"
          aba={aba}
          onAbaChange={setAba}
          abas={[
            {
              valor: 'identificacao',
              rotulo: (
                <>
                  Identificação
                  {identificacaoPendente && (
                    <>
                      <span aria-hidden className="size-1.5 rounded-full bg-destructive" />
                      <span className="sr-only">(pendente)</span>
                    </>
                  )}
                </>
              ),
              conteudo: (
                <Card>
                  <CardHeader>
                    <CardTitle>Identificação</CardTitle>
                    <CardDescription>O que é a ameaça e qual sistema ela coloca em risco.</CardDescription>
                  </CardHeader>
                  <CardContent className="grid gap-4">
                    <div className="grid gap-2">
                      <Label htmlFor="metodologia">Metodologia</Label>
                      <NativeSelect
                        id="metodologia"
                        value={codigoMetodologia}
                        onChange={(e) => trocarMetodologia(e.target.value)}
                      >
                        {metodologias.data.map((m) => (
                          <option key={m.codigo} value={m.codigo}>
                            {m.nome} · v{m.versaoAtual}
                          </option>
                        ))}
                      </NativeSelect>
                    </div>
                    <CamposIdentificacao
                      valor={identificacao}
                      onChange={setIdentificacao}
                      dominiosDisponiveis={catalogo?.dominios}
                      tentouEnviar={tentouEnviar}
                    />
                  </CardContent>
                </Card>
              ),
            },
            ...abasDaAvaliacao(catalogo, rascunho, setRascunho),
          ]}
          aviso={
            <>
              {metodologia.isPending && <p className="text-sm text-muted-foreground">Carregando metodologia…</p>}
              {metodologia.isError && (
                <p className="text-sm text-destructive">Não foi possível carregar a metodologia.</p>
              )}
              {criar.isError && (
                <Alert variant="destructive">
                  <ShieldAlert />
                  <AlertDescription>Não foi possível salvar: {criar.error.message}</AlertDescription>
                </Alert>
              )}
            </>
          }
          cancelarPara="/ameacas"
          rotuloConfirmar={criar.isPending ? 'Salvando…' : 'Confirmar avaliação'}
          confirmarDesabilitado={!catalogo || criar.isPending}
        />
      </div>

      {catalogo && <PreviaAvaliacao metodologia={catalogo} rascunho={rascunho} />}
    </form>
  )
}
