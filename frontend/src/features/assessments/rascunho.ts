import type { Metodologia } from '../methodology/api'
import type { Avaliacao, NovaAvaliacao, TipoClassificacao } from '../threats/api'

/** Estado editável do formulário de avaliação. String vazia = não informado/indeterminado. */
export type RascunhoAvaliacao = {
  classificacoes: Partial<Record<TipoClassificacao, { nivel: string; justificativa: string }>>
  pontuacoes: Record<string, { nota: number | null; justificativa: string } | undefined>
  contencao: string
  comportamento: string
  estadoAmeaca: string
  recursosDisponiveis: string
  resumo: string
  incertezas: string
}

export function rascunhoVazio(): RascunhoAvaliacao {
  return {
    classificacoes: {},
    pontuacoes: {},
    contencao: '',
    comportamento: '',
    estadoAmeaca: '',
    recursosDisponiveis: '',
    resumo: '',
    incertezas: '',
  }
}

/**
 * Rascunho pré-preenchido com uma avaliação anterior (ponto de partida da reavaliação). Só aproveita o que
 * existe na versão de metodologia escolhida; avaliação de outra metodologia não é aproveitada.
 */
export function rascunhoDaAvaliacao(metodologia: Metodologia, avaliacao: Avaliacao | null): RascunhoAvaliacao {
  const rascunho = rascunhoVazio()
  if (!avaliacao || avaliacao.metodologia !== metodologia.codigo) return rascunho

  const niveis = new Set(metodologia.niveisAmeaca.map((n) => n.codigo))
  for (const c of avaliacao.classificacoes) {
    rascunho.classificacoes[c.tipo] = {
      nivel: c.nivel && niveis.has(c.nivel) ? c.nivel : '',
      justificativa: c.justificativa ?? '',
    }
  }
  for (const p of avaliacao.pontuacoes) {
    const atributo = metodologia.atributos.find((a) => a.codigo === p.atributo)
    if (!atributo) continue
    const dentroDaFaixa = p.nota != null && p.nota >= atributo.notaMinima && p.nota <= atributo.notaMaxima
    rascunho.pontuacoes[p.atributo] = { nota: dentroDaFaixa ? p.nota : null, justificativa: p.justificativa ?? '' }
  }
  const opcao = (itens: { codigo: string }[], codigo: string | null) =>
    codigo && itens.some((i) => i.codigo === codigo) ? codigo : ''
  rascunho.contencao = opcao(metodologia.contencao, avaliacao.contencao)
  rascunho.comportamento = opcao(metodologia.comportamento, avaliacao.comportamento)
  rascunho.estadoAmeaca = opcao(metodologia.estadosAmeaca, avaliacao.estadoAmeaca)
  rascunho.recursosDisponiveis = avaliacao.recursosDisponiveis ?? ''
  rascunho.resumo = avaliacao.resumo ?? ''
  rascunho.incertezas = avaliacao.incertezas ?? ''
  return rascunho
}

function textoOuNulo(texto: string | undefined): string | null {
  const limpo = texto?.trim()
  return limpo ? limpo : null
}

export function notasDoRascunho(rascunho: RascunhoAvaliacao): Record<string, number | null | undefined> {
  return Object.fromEntries(Object.entries(rascunho.pontuacoes).map(([codigo, p]) => [codigo, p?.nota]))
}

/** Monta o payload com todas as classificações e atributos da metodologia (omitidos = indeterminados). */
export function paraNovaAvaliacao(metodologia: Metodologia, rascunho: RascunhoAvaliacao): NovaAvaliacao {
  return {
    metodologia: metodologia.codigo,
    classificacoes: metodologia.tiposClassificacao.map(({ codigo }) => {
      const c = rascunho.classificacoes[codigo as TipoClassificacao]
      return {
        tipo: codigo as TipoClassificacao,
        nivel: textoOuNulo(c?.nivel),
        justificativa: textoOuNulo(c?.justificativa),
      }
    }),
    pontuacoes: metodologia.atributos.map(({ codigo }) => {
      const p = rascunho.pontuacoes[codigo]
      return { atributo: codigo, nota: p?.nota ?? null, justificativa: textoOuNulo(p?.justificativa) }
    }),
    contencao: textoOuNulo(rascunho.contencao),
    comportamento: textoOuNulo(rascunho.comportamento),
    estadoAmeaca: textoOuNulo(rascunho.estadoAmeaca),
    recursosDisponiveis: textoOuNulo(rascunho.recursosDisponiveis),
    resumo: textoOuNulo(rascunho.resumo),
    incertezas: textoOuNulo(rascunho.incertezas),
  }
}
