import type { Metodologia } from '../methodology/api'
import type { NovaAvaliacao, TipoClassificacao } from '../threats/api'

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
