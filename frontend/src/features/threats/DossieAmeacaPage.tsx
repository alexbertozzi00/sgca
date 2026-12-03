import { Link, useParams } from 'react-router'

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { ApiError } from '@/lib/api'
import { cn, formatarDataHora } from '@/lib/utils'

import { RadarPerfil } from '../assessments/RadarPerfil'
import { SeloNivel } from '../assessments/SeloNivel'
import { type ItemCatalogo, useVersaoMetodologia } from '../methodology/api'
import { useAmeaca } from './api'

const ORIGENS = { MANUAL: 'Manual', ASSISTIDA_IA: 'Assistida por IA' } as const

function nomeDe(itens: ItemCatalogo[], codigo: string | null): string | null {
  if (!codigo) return null
  return itens.find((i) => i.codigo === codigo)?.nome ?? codigo
}

function Campo({ rotulo, valor }: { rotulo: string; valor: string | null }) {
  return (
    <div className="grid gap-1">
      <dt className="text-xs text-muted-foreground">{rotulo}</dt>
      <dd className={cn('text-sm whitespace-pre-line', !valor && 'text-muted-foreground italic')}>
        {valor ?? 'Não informado'}
      </dd>
    </div>
  )
}

/** Dossiê da ameaça com sua avaliação atual. */
export function DossieAmeacaPage() {
  const { id } = useParams()
  const ameaca = useAmeaca(id)
  const avaliacao = ameaca.data?.avaliacaoAtual ?? null
  const catalogo = useVersaoMetodologia(avaliacao?.metodologia, avaliacao?.versaoMetodologia)

  if (ameaca.isPending) return <p className="text-sm text-muted-foreground">Carregando dossiê…</p>
  if (ameaca.isError) {
    const naoEncontrada = ameaca.error instanceof ApiError && ameaca.error.status === 404
    return (
      <p className="text-sm text-destructive">
        {naoEncontrada ? 'Ameaça não encontrada.' : 'Não foi possível carregar o dossiê.'}
      </p>
    )
  }
  if (avaliacao && catalogo.isPending) return <p className="text-sm text-muted-foreground">Carregando metodologia…</p>

  const dados = ameaca.data
  const metodologia = catalogo.data
  const nivelDe = (codigo: string | null) => metodologia?.niveisAmeaca.find((n) => n.codigo === codigo)
  const classificacoes = avaliacao?.classificacoes ?? []
  const absoluta = classificacoes.find((c) => c.tipo === 'ABSOLUTA')
  const nivelAbsoluto = nivelDe(absoluta?.nivel ?? null)
  const notas = Object.fromEntries((avaliacao?.pontuacoes ?? []).map((p) => [p.atributo, p.nota]))
  const justificativas = Object.fromEntries((avaliacao?.pontuacoes ?? []).map((p) => [p.atributo, p.justificativa]))

  return (
    <div className="grid gap-6">
      <header className="grid gap-2">
        <Link to="/ameacas" className="text-sm text-muted-foreground hover:text-foreground">
          ← Central de ameaças
        </Link>
        <p className="font-mono text-xs tracking-widest text-primary">
          DOSSIÊ
          {avaliacao && (
            <>
              {' '}
              · {avaliacao.metodologia} v{avaliacao.versaoMetodologia} · {ORIGENS[avaliacao.origem]}
            </>
          )}
        </p>
        <h1 className="text-2xl font-semibold">{dados.titulo}</h1>
        <p className="text-sm text-muted-foreground">
          {dados.sistemaReferencia && <>Sistema de referência: {dados.sistemaReferencia} · </>}
          Registrada em {formatarDataHora(dados.criadoEm)}
        </p>
        {dados.dominios.length > 0 && (
          <ul aria-label="Domínios afetados" className="flex flex-wrap gap-1.5">
            {dados.dominios.map((codigo) => (
              <li key={codigo} className="rounded-md border px-2 py-0.5 text-sm">
                {metodologia ? nomeDe(metodologia.dominios, codigo) : codigo}
              </li>
            ))}
          </ul>
        )}
        <p className="max-w-3xl whitespace-pre-line">{dados.descricao}</p>
      </header>

      {!avaliacao || !metodologia ? (
        <p className="text-sm text-muted-foreground">Ameaça sem avaliação registrada.</p>
      ) : (
        <>
          <section aria-label="Classificações" className="grid gap-4 md:grid-cols-3">
            {classificacoes.map((c) => {
              const rotulo = nomeDe(metodologia.tiposClassificacao, c.tipo)
              const destaque = c.tipo === 'ABSOLUTA'
              return (
                <Card key={c.tipo} className={cn('gap-3', destaque && 'border-primary/50')}>
                  <CardHeader>
                    <CardDescription>Classificação {rotulo?.toLowerCase()}</CardDescription>
                  </CardHeader>
                  <CardContent className="grid gap-2">
                    <SeloNivel nivel={nivelDe(c.nivel)} destaque={destaque} />
                    {c.justificativa && <p className="text-sm text-muted-foreground">{c.justificativa}</p>}
                  </CardContent>
                </Card>
              )
            })}
          </section>

          <div className="grid gap-6 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <CardTitle>Perfil dimensional</CardTitle>
              </CardHeader>
              <CardContent>
                <RadarPerfil
                  atributos={metodologia.atributos}
                  notas={notas}
                  justificativas={justificativas}
                  cor={nivelAbsoluto?.cor ?? 'var(--primary)'}
                />
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Notas e justificativas</CardTitle>
              </CardHeader>
              <CardContent>
                <dl className="grid gap-3">
                  {metodologia.atributos.map((a) => (
                    <div key={a.codigo} className="grid grid-cols-[1fr_auto] gap-x-3">
                      <dt className="font-medium">{a.nome}</dt>
                      <dd className={cn('font-mono text-sm', notas[a.codigo] == null && 'text-muted-foreground')}>
                        {notas[a.codigo] ?? 'Indeterminado'}
                      </dd>
                      {justificativas[a.codigo] && (
                        <dd className="col-span-2 text-sm text-muted-foreground">{justificativas[a.codigo]}</dd>
                      )}
                    </div>
                  ))}
                </dl>
              </CardContent>
            </Card>
          </div>

          <Card>
            <CardHeader>
              <CardTitle>Contexto e modificadores</CardTitle>
              <CardDescription>Avaliação registrada em {formatarDataHora(avaliacao.criadoEm)}.</CardDescription>
            </CardHeader>
            <CardContent>
              <dl className="grid gap-4 sm:grid-cols-3">
                <Campo rotulo="Contenção" valor={nomeDe(metodologia.contencao, avaliacao.contencao)} />
                <Campo rotulo="Comportamento" valor={nomeDe(metodologia.comportamento, avaliacao.comportamento)} />
                <Campo rotulo="Estado da ameaça" valor={nomeDe(metodologia.estadosAmeaca, avaliacao.estadoAmeaca)} />
                <div className="grid gap-4 sm:col-span-3">
                  <Campo rotulo="Recursos disponíveis" valor={avaliacao.recursosDisponiveis} />
                  <Campo rotulo="Resumo da análise" valor={avaliacao.resumo} />
                  <Campo rotulo="Incertezas e lacunas de informação" valor={avaliacao.incertezas} />
                </div>
              </dl>
            </CardContent>
          </Card>
        </>
      )}
    </div>
  )
}
