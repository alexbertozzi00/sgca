import { useQuery } from '@tanstack/react-query'

import { apiGet } from '@/lib/api'

export type NivelAmeaca = {
  codigo: string
  ordem: number
  nome: string
  descricao: string
  cor: string
}

/** Significado de uma nota-âncora (0, 3, 5, 7, 10); notas intermediárias são interpoladas. */
export type AncoraAtributo = { nota: number; descricao: string; exemplo: string | null }

export type Atributo = {
  codigo: string
  nome: string
  descricao: string
  ordemExibicao: number
  notaMinima: number
  notaMaxima: number
  /** Em ordem de nota; vazia nas versões sem âncoras (SGCA v0.1). */
  ancoras: AncoraAtributo[]
}

export type ItemCatalogo = { codigo: string; nome: string }

export type MetodologiaResumo = {
  codigo: string
  nome: string
  descricao: string
  versaoAtual: string
}

export type Metodologia = {
  codigo: string
  nome: string
  descricao: string
  versao: string
  status: 'RASCUNHO' | 'ATIVA' | 'DESCONTINUADA'
  referenciaEspecificacao: string
  niveisAmeaca: NivelAmeaca[]
  atributos: Atributo[]
  tiposClassificacao: ItemCatalogo[]
  dominios: ItemCatalogo[]
  contencao: ItemCatalogo[]
  comportamento: ItemCatalogo[]
  estadosAmeaca: ItemCatalogo[]
  /** Risco ou incidente; vazia nas versões que não a definem (SGCA v0.1). */
  natureza: ItemCatalogo[]
  /** Só para riscos; vazia nas versões que não a definem. */
  probabilidade: ItemCatalogo[]
}

export function useMetodologias() {
  return useQuery({
    queryKey: ['metodologias'],
    queryFn: () => apiGet<MetodologiaResumo[]>('/api/v1/methodologies'),
    staleTime: Infinity,
  })
}

export function useMetodologia(codigo: string | undefined) {
  return useQuery({
    queryKey: ['metodologias', codigo],
    queryFn: () => apiGet<Metodologia>(`/api/v1/methodologies/${encodeURIComponent(codigo!)}`),
    enabled: Boolean(codigo),
    staleTime: Infinity,
  })
}

/** Versão específica (renderiza avaliações feitas em versões que deixaram de ser vigentes). */
export function useVersaoMetodologia(codigo: string | undefined, versao: string | undefined) {
  return useQuery({
    queryKey: ['metodologias', codigo, 'versoes', versao],
    queryFn: () =>
      apiGet<Metodologia>(
        `/api/v1/methodologies/${encodeURIComponent(codigo!)}/versions/${encodeURIComponent(versao!)}`,
      ),
    enabled: Boolean(codigo && versao),
    staleTime: Infinity,
  })
}
