import { describe, expect, it, vi } from 'vitest'

import { jsonResponse } from '@/test/utils'

import { ApiError, apiFetch } from './api'

describe('apiFetch', () => {
  it('não envia token CSRF em requisições seguras', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({}))
    vi.stubGlobal('fetch', fetchMock)

    await apiFetch('/api/v1/methodology/current')

    const [, init] = fetchMock.mock.calls[0]
    expect(new Headers(init.headers).has('X-XSRF-TOKEN')).toBe(false)
    expect(init.credentials).toBe('same-origin')
  })

  it('envia o cookie XSRF-TOKEN no header em requisições mutáveis', async () => {
    document.cookie = 'XSRF-TOKEN=abc%3D123'
    const fetchMock = vi.fn().mockResolvedValue(new Response(null, { status: 204 }))
    vi.stubGlobal('fetch', fetchMock)

    await apiFetch('/api/v1/auth/logout', { method: 'POST' })

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [, init] = fetchMock.mock.calls[0]
    expect(new Headers(init.headers).get('X-XSRF-TOKEN')).toBe('abc=123')
  })

  it('obtém o token CSRF antes da primeira requisição mutável', async () => {
    const fetchMock = vi.fn().mockImplementation(async (url: string) => {
      if (url === '/api/v1/auth/csrf') {
        document.cookie = 'XSRF-TOKEN=novo-token'
        return new Response(null, { status: 204 })
      }
      return new Response(null, { status: 204 })
    })
    vi.stubGlobal('fetch', fetchMock)

    await apiFetch('/api/v1/auth/login', { method: 'POST' })

    expect(fetchMock.mock.calls.map(([url]) => url)).toEqual(['/api/v1/auth/csrf', '/api/v1/auth/login'])
    expect(new Headers(fetchMock.mock.calls[1][1].headers).get('X-XSRF-TOKEN')).toBe('novo-token')
  })

  it('converte respostas de erro em ApiError com ProblemDetail', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(jsonResponse({ status: 404, detail: 'Metodologia não encontrada.' }, 404)),
    )

    const error = await apiFetch('/api/v1/methodologies/9.9').catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect((error as ApiError).status).toBe(404)
    expect((error as ApiError).message).toBe('Metodologia não encontrada.')
  })
})
