import { ApiError, apiFetch, apiGet } from '@/lib/api'

export type UsuarioAtual = {
  id: string
  login: string
  nomeExibicao: string | null
}

export const meQueryKey = ['auth', 'me'] as const

/** Usuário da sessão atual, ou `null` se não autenticado. */
export async function fetchMe(): Promise<UsuarioAtual | null> {
  try {
    return await apiGet<UsuarioAtual>('/api/v1/auth/me')
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) return null
    throw error
  }
}

export async function login(username: string, password: string): Promise<void> {
  await apiFetch('/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ username, password }),
  })
}

export async function logout(): Promise<void> {
  await apiFetch('/api/v1/auth/logout', { method: 'POST' })
}
