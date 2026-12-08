import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { jsonResponse, renderWithProviders } from '@/test/utils'

import { LoginPage } from './LoginPage'

function renderLogin() {
  return renderWithProviders(
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/ameacas" element={<p>Área autenticada</p>} />
    </Routes>,
    { route: '/login' },
  )
}

describe('LoginPage', () => {
  it('autentica e redireciona para a área interna', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    let authenticated = false
    const fetchMock = vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
      if (url === '/api/v1/auth/login') {
        const body = init?.body as URLSearchParams
        expect(body.get('username')).toBe('operador')
        expect(body.get('password')).toBe('senha-secreta-123')
        authenticated = true
        return new Response(null, { status: 204 })
      }
      if (url === '/api/v1/auth/me') {
        return authenticated
          ? jsonResponse({ id: '1', login: 'operador', nomeExibicao: null })
          : new Response(null, { status: 401 })
      }
      throw new Error(`URL inesperada: ${url}`)
    })
    vi.stubGlobal('fetch', fetchMock)

    renderLogin()
    await userEvent.type(screen.getByLabelText('Usuário'), 'operador')
    await userEvent.type(screen.getByLabelText('Senha'), 'senha-secreta-123')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByText('Área autenticada')).toBeInTheDocument()
  })

  it('exibe erro em credenciais inválidas sem limpar o usuário digitado', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation(async (url: string) =>
        url === '/api/v1/auth/login'
          ? jsonResponse({ status: 401, detail: 'Usuário ou senha inválidos.' }, 401)
          : new Response(null, { status: 401 }),
      ),
    )

    renderLogin()
    await userEvent.type(screen.getByLabelText('Usuário'), 'operador')
    await userEvent.type(screen.getByLabelText('Senha'), 'errada-errada')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Usuário ou senha inválidos.')
    await waitFor(() => expect(screen.getByLabelText('Usuário')).toHaveValue('operador'))
  })
})
