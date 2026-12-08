import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { jsonResponse, renderWithProviders } from '@/test/utils'

import { MenuUsuario } from './MenuUsuario'

function mockarApi(nomeExibicao: string | null = 'Operador Local') {
  document.cookie = 'XSRF-TOKEN=t'
  const fetchMock = vi.fn().mockImplementation(async (url: string) => {
    if (url === '/api/v1/auth/me') return jsonResponse({ id: '1', login: 'operador', nomeExibicao })
    if (url === '/api/v1/auth/logout') return new Response(null, { status: 204 })
    throw new Error(`URL inesperada: ${url}`)
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

function renderMenu() {
  return renderWithProviders(
    <Routes>
      <Route path="/ameacas" element={<MenuUsuario />} />
      <Route path="/login" element={<p>Tela de login</p>} />
      <Route path="/acesso-por-ia" element={<p>Tela de acesso por IA</p>} />
    </Routes>,
    { route: '/ameacas' },
  )
}

describe('MenuUsuario', () => {
  it('mostra as iniciais do nome de exibição', async () => {
    mockarApi()
    renderMenu()
    expect(await screen.findByRole('button', { name: 'Menu do usuário' })).toHaveTextContent('OL')
  })

  it('usa as duas primeiras letras do login quando não há nome de exibição', async () => {
    mockarApi(null)
    renderMenu()
    expect(await screen.findByRole('button', { name: 'Menu do usuário' })).toHaveTextContent('OP')
  })

  it('abre o menu com nome e login', async () => {
    mockarApi()
    const user = userEvent.setup()
    renderMenu()
    await user.click(await screen.findByRole('button', { name: 'Menu do usuário' }))

    const menu = await screen.findByRole('menu')
    expect(menu).toHaveTextContent('Operador Local')
    expect(menu).toHaveTextContent('operador')
  })

  it('leva à tela de acesso por IA', async () => {
    mockarApi()
    const user = userEvent.setup()
    renderMenu()
    await user.click(await screen.findByRole('button', { name: 'Menu do usuário' }))
    await user.click(await screen.findByRole('menuitem', { name: 'Acesso por IA' }))

    expect(await screen.findByText('Tela de acesso por IA')).toBeInTheDocument()
  })

  it('sai chamando o logout e navega para /login', async () => {
    const fetchMock = mockarApi()
    const user = userEvent.setup()
    renderMenu()
    await user.click(await screen.findByRole('button', { name: 'Menu do usuário' }))
    await user.click(await screen.findByRole('menuitem', { name: 'Sair' }))

    expect(await screen.findByText('Tela de login')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/logout', expect.objectContaining({ method: 'POST' }))
  })
})
