import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { apiDelete, apiGet, apiPost, apiPut } from '@/lib/api'

export type TipoClassificacao = 'ABSOLUTA' | 'RELATIVA' | 'POTENCIAL'

/** `nivel` é o código do nível na versão da metodologia; `null` = desconhecida. */
export type Classificacao = { tipo: TipoClassificacao; nivel: string | null; justificativa: string | null }

/** `nota` `null` = indeterminada (nunca tratada como zero). */
export type Pontuacao = { atributo: string; nota: number | null; justificativa: string | null }

/** `AGENTE_IA`: gravada por um agente externo via MCP, sem revisão dentro do SGCA. */
export type OrigemAvaliacao = 'MANUAL' | 'ASSISTIDA_IA' | 'AGENTE_IA'

export type Avaliacao = {
  id: string
  metodologia: string
  versaoMetodologia: string
  origem: OrigemAvaliacao
  /** Nome do token com que o agente gravou (`AGENTE_IA`); `null` nas demais origens ou se o token foi revogado. */
  tokenAcessoNome: string | null
  classificacoes: Classificacao[]
  pontuacoes: Pontuacao[]
  /** `null` nas versões sem natureza (SGCA v0.1). */
  natureza: string | null
  /** Só para riscos; `null` em incidentes e nas versões sem natureza. */
  probabilidade: string | null
  contencao: string | null
  comportamento: string | null
  estadoAmeaca: string | null
  recursosDisponiveis: string | null
  resumo: string | null
  incertezas: string | null
  criadoEm: string
}

export type Ameaca = {
  id: string
  titulo: string
  descricao: string
  sistemaReferencia: string
  dominios: string[]
  criadoEm: string
  atualizadoEm: string
  /** `null` = ameaça ativa. */
  arquivadoEm: string | null
  avaliacaoAtual: Avaliacao | null
}

export type AmeacaResumo = {
  id: string
  titulo: string
  sistemaReferencia: string
  criadoEm: string
  arquivadoEm: string | null
  /** Origem da avaliação atual; `null` se a ameaça não tiver avaliação. */
  origemUltimaAvaliacao: OrigemAvaliacao | null
}

export type NovaAvaliacao = {
  metodologia: string
  classificacoes: Classificacao[]
  pontuacoes: Pontuacao[]
  /** `null` nas versões sem natureza (SGCA v0.1). */
  natureza: string | null
  /** Só para riscos; `null` em incidentes e nas versões sem natureza. */
  probabilidade: string | null
  contencao: string | null
  comportamento: string | null
  estadoAmeaca: string | null
  recursosDisponiveis: string | null
  resumo: string | null
  incertezas: string | null
}

/** Identificação editável da ameaça (classificações e notas mudam só por reavaliação). */
export type IdentificacaoAmeaca = {
  titulo: string
  descricao: string
  sistemaReferencia: string
  dominios: string[]
}

export type NovaAmeaca = IdentificacaoAmeaca & { avaliacao: NovaAvaliacao }

// Listas em ['ameacas', 'lista', arquivadas]; dossiês em ['ameacas', id].
const ameacasQueryKey = ['ameacas'] as const
const listasQueryKey = [...ameacasQueryKey, 'lista'] as const

const urlAmeaca = (id: string) => `/api/v1/threats/${encodeURIComponent(id)}`

export function useAmeacas(arquivadas = false) {
  return useQuery({
    queryKey: [...listasQueryKey, arquivadas],
    queryFn: () => apiGet<AmeacaResumo[]>(`/api/v1/threats${arquivadas ? '?arquivadas=true' : ''}`),
  })
}

export function useAmeaca(id: string | undefined) {
  return useQuery({
    queryKey: [...ameacasQueryKey, id],
    queryFn: () => apiGet<Ameaca>(urlAmeaca(id!)),
    enabled: Boolean(id),
  })
}

/** Guarda o dossiê devolvido pela API e atualiza as listas (ativas e arquivadas). */
function useAtualizarCache() {
  const queryClient = useQueryClient()
  return async (ameaca: Ameaca) => {
    queryClient.setQueryData([...ameacasQueryKey, ameaca.id], ameaca)
    await queryClient.invalidateQueries({ queryKey: listasQueryKey })
  }
}

export function useCriarAmeaca() {
  const atualizarCache = useAtualizarCache()
  return useMutation({
    mutationFn: (nova: NovaAmeaca) => apiPost<Ameaca>('/api/v1/threats', nova),
    onSuccess: atualizarCache,
  })
}

export function useEditarAmeaca(id: string) {
  const atualizarCache = useAtualizarCache()
  return useMutation({
    mutationFn: (identificacao: IdentificacaoAmeaca) => apiPut<Ameaca>(urlAmeaca(id), identificacao),
    onSuccess: atualizarCache,
  })
}

/** Nova avaliação; a anterior continua no histórico. */
export function useReavaliarAmeaca(id: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (avaliacao: NovaAvaliacao) => apiPost<Avaliacao>(`${urlAmeaca(id)}/assessments`, avaliacao),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: [...ameacasQueryKey, id] }),
  })
}

export function useArquivarAmeaca(id: string) {
  const atualizarCache = useAtualizarCache()
  return useMutation({
    mutationFn: (arquivar: boolean) => apiPost<Ameaca>(`${urlAmeaca(id)}/${arquivar ? 'archive' : 'restore'}`),
    onSuccess: atualizarCache,
  })
}

/** Exclusão definitiva (só ameaças arquivadas), com todas as avaliações. */
export function useExcluirAmeaca(id: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => apiDelete(urlAmeaca(id)),
    onSuccess: async () => {
      queryClient.removeQueries({ queryKey: [...ameacasQueryKey, id], exact: true })
      await queryClient.invalidateQueries({ queryKey: listasQueryKey })
    },
  })
}
