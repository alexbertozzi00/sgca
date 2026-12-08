import { Info } from 'lucide-react'

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { cn } from '@/lib/utils'

import type { AncoraAtributo, Atributo, ItemCatalogo, Metodologia } from '../methodology/api'
import type { TipoClassificacao } from '../threats/api'
import { exigeProbabilidade, pendenciasAvaliacao, type RascunhoAvaliacao } from './rascunho'

type Props = {
  metodologia: Metodologia
  rascunho: RascunhoAvaliacao
  onChange: (rascunho: RascunhoAvaliacao) => void
  /** Exibe as pendências (natureza, probabilidade) só depois da primeira tentativa de envio. */
  tentouEnviar?: boolean
}

/** Resumo das definições da metodologia SGCA v0.2 (seções 3.1 a 3.3). */
const DESCRICOES_CLASSIFICACAO: Record<string, string> = {
  ABSOLUTA:
    'Ignora quem enfrenta: classe do dano plausível agora (num risco, se ocorresse hoje), ajustada em até ±1 pela dificuldade, pelo crescimento em curso e pela urgência.',
  RELATIVA: 'Considerando os recursos de quem enfrenta: que dano vai de fato acontecer e quanto custará recuperar.',
  POTENCIAL: 'Teto: o pior desfecho plausível se nenhuma resposta for dada, sem prazo.',
}

/**
 * Campos de uma avaliação, divididos em três seções (classificações, perfil e contexto) para que a página
 * decida o layout. Compartilhados entre cadastro e reavaliação; o estado fica no rascunho do chamador.
 */
export function CamposClassificacoes({ metodologia, rascunho, onChange, tentouEnviar = false }: Props) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Classificações</CardTitle>
        <CardDescription>Independentes entre si. Deixe indeterminada quando não houver informação suficiente.</CardDescription>
      </CardHeader>
      <CardContent className="grid gap-5">
        {metodologia.natureza.length > 0 && (
          <CamposNatureza metodologia={metodologia} rascunho={rascunho} onChange={onChange} tentouEnviar={tentouEnviar} />
        )}
        {metodologia.tiposClassificacao.map(({ codigo, nome }) => {
          const tipo = codigo as TipoClassificacao
          const atual = rascunho.classificacoes[tipo] ?? { nivel: '', justificativa: '' }
          const nivel = metodologia.niveisAmeaca.find((n) => n.codigo === atual.nivel)
          const alterarClassificacao = (parcial: Partial<typeof atual>) =>
            onChange({ ...rascunho, classificacoes: { ...rascunho.classificacoes, [tipo]: { ...atual, ...parcial } } })
          return (
            <div key={codigo} className="grid gap-2 sm:grid-cols-[12rem_1fr] sm:gap-x-4">
              <div className="grid content-start gap-1">
                <Label htmlFor={`classificacao-${codigo}`}>{nome}</Label>
                <p className="text-xs text-muted-foreground">{DESCRICOES_CLASSIFICACAO[codigo]}</p>
              </div>
              <div className="grid gap-2">
                <div className="flex items-center gap-2">
                  <span
                    aria-hidden
                    className={cn('h-9 w-1.5 shrink-0 rounded-full', !nivel && 'border border-dashed')}
                    style={nivel ? { backgroundColor: nivel.cor } : undefined}
                  />
                  <div className="flex-1">
                    <NativeSelect
                      id={`classificacao-${codigo}`}
                      value={atual.nivel}
                      onChange={(e) => alterarClassificacao({ nivel: e.target.value })}
                    >
                      <option value="">Indeterminada</option>
                      {metodologia.niveisAmeaca.map((n) => (
                        <option key={n.codigo} value={n.codigo}>
                          {String(n.ordem).padStart(2, '0')} · {n.nome}
                        </option>
                      ))}
                    </NativeSelect>
                  </div>
                </div>
                {nivel && <p className="text-xs text-muted-foreground">{nivel.descricao}</p>}
                <Textarea
                  aria-label={`Justificativa da classificação ${nome.toLowerCase()}`}
                  placeholder="Justificativa"
                  rows={2}
                  maxLength={4000}
                  value={atual.justificativa}
                  onChange={(e) => alterarClassificacao({ justificativa: e.target.value })}
                />
              </div>
            </div>
          )
        })}
      </CardContent>
    </Card>
  )
}

/** Natureza (obrigatória) e probabilidade (só para riscos), nas versões que as definem. */
function CamposNatureza({ metodologia, rascunho, onChange, tentouEnviar }: Required<Props>) {
  const pendencias = tentouEnviar ? pendenciasAvaliacao(metodologia, rascunho) : {}

  return (
    <div className="grid gap-4 border-b pb-5 sm:grid-cols-2">
      <SeletorOpcao
        id="natureza"
        rotulo="Natureza"
        vazio="Selecione"
        itens={metodologia.natureza}
        valor={rascunho.natureza}
        erro={pendencias.natureza}
        onChange={(natureza) => onChange({ ...rascunho, natureza })}
      />
      {exigeProbabilidade(rascunho) && (
        <SeletorOpcao
          id="probabilidade"
          rotulo="Probabilidade"
          vazio="Selecione"
          itens={metodologia.probabilidade}
          valor={rascunho.probabilidade}
          erro={pendencias.probabilidade}
          onChange={(probabilidade) => onChange({ ...rascunho, probabilidade })}
        />
      )}
      <p className="text-xs text-muted-foreground sm:col-span-2">
        Risco: pode acontecer; classifique o dano como se ele se materializasse hoje. Incidente: já está acontecendo. A
        probabilidade não altera a classe.
      </p>
    </div>
  )
}

export function CamposPerfil({ metodologia, rascunho, onChange }: Props) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Perfil dimensional</CardTitle>
        <CardDescription>Quanto maior a nota, maior a criticidade. “?” = indeterminado (não é zero).</CardDescription>
      </CardHeader>
      <CardContent className="grid gap-5">
        {metodologia.atributos.map((atributo) => (
          <CampoNota
            key={atributo.codigo}
            atributo={atributo}
            valor={rascunho.pontuacoes[atributo.codigo] ?? { nota: null, justificativa: '' }}
            onChange={(valor) =>
              onChange({ ...rascunho, pontuacoes: { ...rascunho.pontuacoes, [atributo.codigo]: valor } })
            }
          />
        ))}
      </CardContent>
    </Card>
  )
}

export function CamposContexto({ metodologia, rascunho, onChange }: Props) {
  function alterar(parcial: Partial<RascunhoAvaliacao>) {
    onChange({ ...rascunho, ...parcial })
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Contexto e modificadores</CardTitle>
      </CardHeader>
      <CardContent className="grid gap-4">
        <div className="grid gap-4 sm:grid-cols-3">
          <SeletorOpcao
            id="contencao"
            rotulo="Contenção"
            itens={metodologia.contencao}
            valor={rascunho.contencao}
            onChange={(contencao) => alterar({ contencao })}
          />
          <SeletorOpcao
            id="comportamento"
            rotulo="Comportamento"
            itens={metodologia.comportamento}
            valor={rascunho.comportamento}
            onChange={(comportamento) => alterar({ comportamento })}
          />
          <SeletorOpcao
            id="estado-ameaca"
            rotulo="Estado da ameaça"
            itens={metodologia.estadosAmeaca}
            valor={rascunho.estadoAmeaca}
            onChange={(estadoAmeaca) => alterar({ estadoAmeaca })}
          />
        </div>
        <CampoTexto
          id="recursos"
          rotulo="Recursos disponíveis"
          dica="Equipe, tempo, conhecimento, ferramentas, orçamento, apoio…"
          valor={rascunho.recursosDisponiveis}
          onChange={(recursosDisponiveis) => alterar({ recursosDisponiveis })}
        />
        <CampoTexto id="resumo" rotulo="Resumo da análise" valor={rascunho.resumo} onChange={(resumo) => alterar({ resumo })} />
        <CampoTexto
          id="incertezas"
          rotulo="Incertezas e lacunas de informação"
          valor={rascunho.incertezas}
          onChange={(incertezas) => alterar({ incertezas })}
        />
      </CardContent>
    </Card>
  )
}

function CampoNota({
  atributo,
  valor,
  onChange,
}: {
  atributo: Atributo
  valor: { nota: number | null; justificativa: string }
  onChange: (valor: { nota: number | null; justificativa: string }) => void
}) {
  const opcoes: (number | null)[] = [null]
  for (let n = atributo.notaMinima; n <= atributo.notaMaxima; n++) opcoes.push(n)

  return (
    <fieldset className="grid gap-2">
      <legend className="mb-1 flex w-full flex-wrap items-baseline justify-between gap-x-3">
        <span className="flex items-center gap-1.5 font-medium">
          {atributo.nome}
          {atributo.ancoras.length > 0 && <DicaAncoras atributo={atributo} />}
        </span>
        <span className="text-xs text-muted-foreground">{atributo.descricao}</span>
      </legend>
      <div className="flex flex-wrap gap-1">
        {opcoes.map((nota) => (
          <label
            key={nota ?? 'indeterminado'}
            className="grid h-8 min-w-8 cursor-pointer place-items-center rounded-md border px-2 font-mono text-sm transition-colors hover:bg-accent has-checked:border-primary has-checked:bg-primary has-checked:text-primary-foreground has-focus-visible:ring-[3px] has-focus-visible:ring-ring/50"
          >
            <input
              type="radio"
              className="sr-only"
              name={`nota-${atributo.codigo}`}
              value={nota ?? ''}
              checked={valor.nota === nota}
              aria-label={nota === null ? `${atributo.nome}: indeterminado` : `${atributo.nome}: ${nota}`}
              onChange={() => onChange({ ...valor, nota })}
            />
            {nota ?? '?'}
          </label>
        ))}
      </div>
      {valor.nota !== null && atributo.ancoras.length > 0 && <AncorasDaNota ancoras={atributo.ancoras} nota={valor.nota} />}
      <Input
        aria-label={`Justificativa de ${atributo.nome}`}
        placeholder="Justificativa (opcional)"
        maxLength={4000}
        value={valor.justificativa}
        onChange={(e) => onChange({ ...valor, justificativa: e.target.value })}
      />
    </fieldset>
  )
}

/** As cinco âncoras do atributo, numa dica acessível pelo teclado. */
function DicaAncoras({ atributo }: { atributo: Atributo }) {
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <button
          type="button"
          aria-label={`Âncoras de ${atributo.nome}`}
          className="rounded-full text-muted-foreground outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50"
        >
          <Info className="size-3.5" aria-hidden />
        </button>
      </TooltipTrigger>
      <TooltipContent className="max-w-sm text-left">
        <ul className="grid gap-1">
          {atributo.ancoras.map((a) => (
            <li key={a.nota}>
              <span className="font-mono">{a.nota}</span> · {a.descricao}
            </li>
          ))}
        </ul>
      </TooltipContent>
    </Tooltip>
  )
}

/** Âncora da nota escolhida; entre duas âncoras, mostra as duas (a nota é interpolada). */
function AncorasDaNota({ ancoras, nota }: { ancoras: AncoraAtributo[]; nota: number }) {
  const exata = ancoras.find((a) => a.nota === nota)
  const abaixo = ancoras.findLast((a) => a.nota < nota)
  const acima = ancoras.find((a) => a.nota > nota)
  const exibidas = exata ? [exata] : [abaixo, acima].filter((a) => a !== undefined)

  return (
    <ul aria-label="Âncoras da nota escolhida" className="grid gap-0.5 text-xs text-muted-foreground">
      {!exata && <li>Entre as âncoras:</li>}
      {exibidas.map((a) => (
        <li key={a.nota}>
          <span className="font-mono">{a.nota}</span> · {a.descricao}
          {a.exemplo && <span className="italic"> Ex.: {a.exemplo}</span>}
        </li>
      ))}
    </ul>
  )
}

function SeletorOpcao({
  id,
  rotulo,
  vazio = 'Não informado',
  itens,
  valor,
  erro,
  onChange,
}: {
  id: string
  rotulo: string
  /** Rótulo da opção vazia. */
  vazio?: string
  itens: ItemCatalogo[]
  valor: string
  erro?: string
  onChange: (valor: string) => void
}) {
  return (
    <div className="grid content-start gap-2">
      <Label htmlFor={id}>{rotulo}</Label>
      <NativeSelect
        id={id}
        value={valor}
        aria-invalid={erro ? true : undefined}
        aria-describedby={erro ? `${id}-erro` : undefined}
        onChange={(e) => onChange(e.target.value)}
      >
        <option value="">{vazio}</option>
        {itens.map((item) => (
          <option key={item.codigo} value={item.codigo}>
            {item.nome}
          </option>
        ))}
      </NativeSelect>
      {erro && (
        <p id={`${id}-erro`} className="text-xs text-destructive">
          {erro}
        </p>
      )}
    </div>
  )
}

function CampoTexto({
  id,
  rotulo,
  dica,
  valor,
  onChange,
}: {
  id: string
  rotulo: string
  dica?: string
  valor: string
  onChange: (valor: string) => void
}) {
  return (
    <div className="grid gap-2">
      <Label htmlFor={id}>{rotulo}</Label>
      <Textarea id={id} rows={2} maxLength={4000} placeholder={dica} value={valor} onChange={(e) => onChange(e.target.value)} />
    </div>
  )
}
