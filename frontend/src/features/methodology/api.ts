import { useQuery } from '@tanstack/react-query'

import { apiGet } from '@/lib/api'

export type NivelAmeaca = {
  codigo: string
  ordem: number
  nome: string
  descricao: string
  cor: string
}

export type Atributo = {
  codigo: string
  nome: string
  descricao: string
  ordemExibicao: number
  notaMinima: number
  notaMaxima: number
}

export type ItemCatalogo = { codigo: string; nome: string }

export type Metodologia = {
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
}

export function useMetodologiaAtual() {
  return useQuery({
    queryKey: ['metodologia', 'atual'],
    queryFn: () => apiGet<Metodologia>('/api/v1/methodology/current'),
    staleTime: Infinity,
  })
}
