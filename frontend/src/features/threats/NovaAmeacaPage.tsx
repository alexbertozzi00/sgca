import { ShieldAlert } from 'lucide-react'
import { type FormEvent, useState } from 'react'
import { Link, useNavigate } from 'react-router'

import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'

import { CamposAvaliacao } from '../assessments/CamposAvaliacao'
import { RadarPerfil } from '../assessments/RadarPerfil'
import { notasDoRascunho, paraNovaAvaliacao, rascunhoVazio } from '../assessments/rascunho'
import { SeloNivel } from '../assessments/SeloNivel'
import { useMetodologia, useMetodologias } from '../methodology/api'
import { useCriarAmeaca } from './api'

/** Cadastro manual: ameaça + primeira avaliação, salvas juntas. */
export function NovaAmeacaPage() {
  const navigate = useNavigate()
  const metodologias = useMetodologias()
  const [codigoEscolhido, setCodigoEscolhido] = useState<string>()
  const codigoMetodologia = codigoEscolhido ?? metodologias.data?.[0]?.codigo
  const metodologia = useMetodologia(codigoMetodologia)
  const criar = useCriarAmeaca()

  const [titulo, setTitulo] = useState('')
  const [descricao, setDescricao] = useState('')
  const [sistemaReferencia, setSistemaReferencia] = useState('')
  const [dominios, setDominios] = useState<string[]>([])
  const [rascunho, setRascunho] = useState(rascunhoVazio)
  const [tentouEnviar, setTentouEnviar] = useState(false)

  if (metodologias.isPending) return <p className="text-sm text-muted-foreground">Carregando metodologias…</p>
  if (metodologias.isError || metodologias.data.length === 0) {
    return <p className="text-sm text-destructive">Nenhuma metodologia disponível para avaliação.</p>
  }

  const tituloInvalido = tentouEnviar && !titulo.trim()
  const descricaoInvalida = tentouEnviar && !descricao.trim()
  const catalogo = metodologia.data
  const nivelAbsoluto = catalogo?.niveisAmeaca.find((n) => n.codigo === rascunho.classificacoes.ABSOLUTA?.nivel)

  function trocarMetodologia(codigo: string) {
    setCodigoEscolhido(codigo)
    // Níveis e atributos são próprios de cada metodologia.
    setRascunho(rascunhoVazio())
  }

  function alternarDominio(codigo: string) {
    setDominios((atuais) => (atuais.includes(codigo) ? atuais.filter((d) => d !== codigo) : [...atuais, codigo]))
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setTentouEnviar(true)
    if (!catalogo || !titulo.trim() || !descricao.trim()) return
    criar.mutate(
      {
        titulo: titulo.trim(),
        descricao: descricao.trim(),
        sistemaReferencia: sistemaReferencia.trim() || null,
        dominios,
        avaliacao: paraNovaAvaliacao(catalogo, rascunho),
      },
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
            <div className="grid gap-2">
              <Label htmlFor="titulo">Título</Label>
              <Input
                id="titulo"
                maxLength={200}
                aria-invalid={tituloInvalido || undefined}
                value={titulo}
                onChange={(e) => setTitulo(e.target.value)}
              />
              {tituloInvalido && <p className="text-xs text-destructive">Informe o título.</p>}
            </div>
            <div className="grid gap-2">
              <Label htmlFor="descricao">Descrição</Label>
              <Textarea
                id="descricao"
                rows={4}
                maxLength={10000}
                aria-invalid={descricaoInvalida || undefined}
                value={descricao}
                onChange={(e) => setDescricao(e.target.value)}
              />
              {descricaoInvalida && <p className="text-xs text-destructive">Informe a descrição.</p>}
            </div>
            <div className="grid gap-2">
              <Label htmlFor="sistema-referencia">Sistema de referência</Label>
              <Input
                id="sistema-referencia"
                maxLength={200}
                placeholder="Organização, projeto, pessoa, operação…"
                value={sistemaReferencia}
                onChange={(e) => setSistemaReferencia(e.target.value)}
              />
            </div>
            {catalogo && (
              <fieldset className="grid gap-2">
                <legend className="mb-2 text-sm font-medium">Domínios afetados</legend>
                <div className="flex flex-wrap gap-1.5">
                  {catalogo.dominios.map((d) => (
                    <label
                      key={d.codigo}
                      className="cursor-pointer rounded-md border px-2.5 py-1 text-sm transition-colors hover:bg-accent has-checked:border-primary has-checked:text-primary has-focus-visible:ring-[3px] has-focus-visible:ring-ring/50"
                    >
                      <input
                        type="checkbox"
                        className="sr-only"
                        checked={dominios.includes(d.codigo)}
                        onChange={() => alternarDominio(d.codigo)}
                      />
                      {d.nome}
                    </label>
                  ))}
                </div>
              </fieldset>
            )}
          </CardContent>
        </Card>

        {metodologia.isPending && <p className="text-sm text-muted-foreground">Carregando metodologia…</p>}
        {metodologia.isError && <p className="text-sm text-destructive">Não foi possível carregar a metodologia.</p>}
        {catalogo && <CamposAvaliacao metodologia={catalogo} rascunho={rascunho} onChange={setRascunho} />}

        {criar.isError && (
          <Alert variant="destructive">
            <ShieldAlert />
            <AlertDescription>Não foi possível salvar: {criar.error.message}</AlertDescription>
          </Alert>
        )}
        <div className="flex justify-end gap-2">
          <Button variant="outline" asChild>
            <Link to="/ameacas">Cancelar</Link>
          </Button>
          <Button type="submit" disabled={!catalogo || criar.isPending}>
            {criar.isPending ? 'Salvando…' : 'Confirmar avaliação'}
          </Button>
        </div>
      </div>

      {catalogo && (
        <aside className="lg:sticky lg:top-6">
          <Card>
            <CardHeader>
              <CardTitle>Prévia</CardTitle>
              <CardDescription>Atualizada conforme o preenchimento.</CardDescription>
            </CardHeader>
            <CardContent className="grid gap-4">
              <div className="grid gap-1">
                <span className="text-xs text-muted-foreground">Classificação absoluta</span>
                <SeloNivel nivel={nivelAbsoluto} destaque />
              </div>
              <RadarPerfil
                atributos={catalogo.atributos}
                notas={notasDoRascunho(rascunho)}
                cor={nivelAbsoluto?.cor ?? 'var(--primary)'}
              />
            </CardContent>
          </Card>
        </aside>
      )}
    </form>
  )
}
