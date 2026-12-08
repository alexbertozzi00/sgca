/**
 * Cliente HTTP da API. Autenticação por cookie de sessão (mesma origem) e
 * proteção CSRF no padrão SPA: o backend emite o cookie XSRF-TOKEN e toda
 * requisição mutável o reenvia no header X-XSRF-TOKEN.
 */

const CSRF_COOKIE = 'XSRF-TOKEN'
const CSRF_HEADER = 'X-XSRF-TOKEN'
const SAFE_METHODS = new Set(['GET', 'HEAD', 'OPTIONS'])

export type ProblemDetail = {
  type?: string
  title?: string
  status?: number
  detail?: string
}

export class ApiError extends Error {
  readonly status: number
  readonly problem?: ProblemDetail

  constructor(status: number, problem?: ProblemDetail) {
    super(problem?.detail ?? problem?.title ?? `Erro HTTP ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }
}

export function readCookie(name: string): string | undefined {
  return document.cookie
    .split('; ')
    .find((c) => c.startsWith(`${name}=`))
    ?.slice(name.length + 1)
}

async function csrfToken(): Promise<string> {
  let token = readCookie(CSRF_COOKIE)
  if (!token) {
    await fetch('/api/v1/auth/csrf', { credentials: 'same-origin' })
    token = readCookie(CSRF_COOKIE)
  }
  if (!token) throw new ApiError(0, { detail: 'Não foi possível obter o token CSRF.' })
  return decodeURIComponent(token)
}

export async function apiFetch(path: string, init: RequestInit = {}): Promise<Response> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (!SAFE_METHODS.has(method)) {
    headers.set(CSRF_HEADER, await csrfToken())
  }

  const response = await fetch(path, { ...init, method, headers, credentials: 'same-origin' })
  if (!response.ok) {
    let problem: ProblemDetail | undefined
    try {
      problem = (await response.json()) as ProblemDetail
    } catch {
      problem = undefined
    }
    throw new ApiError(response.status, problem)
  }
  return response
}

export async function apiGet<T>(path: string): Promise<T> {
  const response = await apiFetch(path)
  return (await response.json()) as T
}

async function enviarJson<T>(method: 'POST' | 'PUT', path: string, body: unknown): Promise<T> {
  const response = await apiFetch(path, {
    method,
    ...(body === undefined ? {} : { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  })
  return (await response.json()) as T
}

/** POST com corpo JSON opcional (ações como arquivar não têm corpo). */
export function apiPost<T>(path: string, body?: unknown): Promise<T> {
  return enviarJson<T>('POST', path, body)
}

export function apiPut<T>(path: string, body: unknown): Promise<T> {
  return enviarJson<T>('PUT', path, body)
}

export async function apiDelete(path: string): Promise<void> {
  await apiFetch(path, { method: 'DELETE' })
}
