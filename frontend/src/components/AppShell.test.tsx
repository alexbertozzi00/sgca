import { screen } from '@testing-library/react'
import { Route, Routes } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { jsonResponse, renderWithProviders } from '@/test/utils'

import { AppShell } from './AppShell'

function renderShell(rota: string) {
  return renderWithProviders(
    <Routes>
      <Route element={<AppShell />}>
        <Route path="/ameacas" element={<p>Lista de ameaças</p>} />
        <Route path="/ameacas/nova" element={<p>Formulário de nova ameaça</p>} />
      </Route>
    </Routes>,
    { route: rota },
  )
}

describe('AppShell', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation(async (url: string) => {
        if (url === '/api/v1/auth/me') return jsonResponse({ id: '1', login: 'operador', nomeExibicao: null })
        throw new Error(`URL inesperada: ${url}`)
      }),
    )
  })

  it('mostra o atalho "Nova ameaça" no cabeçalho fora do formulário', async () => {
    renderShell('/ameacas')

    expect(await screen.findByText('Lista de ameaças')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Nova ameaça' })).toHaveAttribute('href', '/ameacas/nova')
    expect(screen.getByRole('link', { name: 'SGCA — início' })).toHaveAttribute('href', '/ameacas')
  })

  it('esconde o atalho "Nova ameaça" quando já está no formulário', async () => {
    renderShell('/ameacas/nova')

    expect(await screen.findByText('Formulário de nova ameaça')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Nova ameaça' })).not.toBeInTheDocument()
  })
})
