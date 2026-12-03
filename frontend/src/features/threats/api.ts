import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { apiGet, apiPost } from '@/lib/api'

export type TipoClassificacao = 'ABSOLUTA' | 'RELATIVA' | 'POTENCIAL'

/** `nivel` é o código do nível na versão da metodologia; `null` = desconhecida. */
export type Classificacao = { tipo: TipoClassificacao; nivel: string | null; justificativa: string | null }

/** `nota` `null` = indeterminada (nunca tratada como zero). */
export type Pontuacao = { atributo: string; nota: number | null; justificativa: string | null }

export type Avaliacao = {
  id: string
  metodologia: string
  versaoMetodologia: string
  origem: 'MANUAL' | 'ASSISTIDA_IA'
  classificacoes: Classificacao[]
  pontuacoes: Pontuacao[]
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
  sistemaReferencia: string | null
  dominios: string[]
  criadoEm: string
  atualizadoEm: string
  avaliacaoAtual: Avaliacao | null
}

export type AmeacaResumo = { id: string; titulo: string; sistemaReferencia: string | null; criadoEm: string }

export type NovaAvaliacao = {
  metodologia: string
  classificacoes: Classificacao[]
  pontuacoes: Pontuacao[]
  contencao: string | null
  comportamento: string | null
  estadoAmeaca: string | null
  recursosDisponiveis: string | null
  resumo: string | null
  incertezas: string | null
}

export type NovaAmeaca = {
  titulo: string
  descricao: string
  sistemaReferencia: string | null
  dominios: string[]
  avaliacao: NovaAvaliacao
}

const ameacasQueryKey = ['ameacas'] as const

export function useAmeacas() {
  return useQuery({ queryKey: ameacasQueryKey, queryFn: () => apiGet<AmeacaResumo[]>('/api/v1/threats') })
}

export function useAmeaca(id: string | undefined) {
  return useQuery({
    queryKey: [...ameacasQueryKey, id],
    queryFn: () => apiGet<Ameaca>(`/api/v1/threats/${encodeURIComponent(id!)}`),
    enabled: Boolean(id),
  })
}

export function useCriarAmeaca() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (nova: NovaAmeaca) => apiPost<Ameaca>('/api/v1/threats', nova),
    onSuccess: async (criada) => {
      queryClient.setQueryData([...ameacasQueryKey, criada.id], criada)
      await queryClient.invalidateQueries({ queryKey: ameacasQueryKey, exact: true })
    },
  })
}
