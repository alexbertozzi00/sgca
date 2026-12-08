import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { apiDelete, apiGet, apiPost } from '@/lib/api'

/** Token de acesso pessoal (agentes de IA via MCP). A listagem nunca traz o valor do token. */
export type TokenAcesso = {
  id: string
  nome: string
  /** Início do token (`sgca_ab12…`), só para reconhecê-lo. */
  prefixo: string
  criadoEm: string
  /** `null` = nunca usado. */
  ultimoUsoEm: string | null
}

/** Resposta da criação: a única vez em que o token aparece em claro. */
export type TokenAcessoCriado = Omit<TokenAcesso, 'ultimoUsoEm'> & { token: string }

const tokensQueryKey = ['tokens-acesso'] as const
const URL_TOKENS = '/api/v1/access-tokens'

export function useTokensAcesso() {
  return useQuery({ queryKey: tokensQueryKey, queryFn: () => apiGet<TokenAcesso[]>(URL_TOKENS) })
}

export function useCriarTokenAcesso() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (nome: string) => apiPost<TokenAcessoCriado>(URL_TOKENS, { nome }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: tokensQueryKey }),
  })
}

/** Revogar apaga o token: o agente que o usa perde o acesso na hora. */
export function useRevogarTokenAcesso() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => apiDelete(`${URL_TOKENS}/${encodeURIComponent(id)}`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: tokensQueryKey }),
  })
}
