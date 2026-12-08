import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { ameacaTeste, metodologiaTeste } from '@/test/fixtures'
import { jsonResponse, renderWithProviders } from '@/test/utils'

import { EditarAmeacaPage } from './EditarAmeacaPage'

function renderEdicao(onPut: (body: unknown) => Response) {
  const fetchMock = vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
    if (url === '/api/v1/threats/a1' && init?.method === 'PUT') return onPut(JSON.parse(init.body as string))
    if (url === '/api/v1/threats/a1') return jsonResponse(ameacaTeste)
    if (url === '/api/v1/methodologies') {
      return jsonResponse([{ codigo: 'SGCA', nome: 'SGCA', descricao: 'x', versaoAtual: '0.1' }])
    }
    if (url === '/api/v1/methodologies/SGCA') return jsonResponse(metodologiaTeste)
    throw new Error(`URL inesperada: ${url}`)
  })
  vi.stubGlobal('fetch', fetchMock)
  renderWithProviders(
    <Routes>
      <Route path="/ameacas/:id/editar" element={<EditarAmeacaPage />} />
      <Route path="/ameacas/:id" element={<p>Dossiê aberto</p>} />
    </Routes>,
    { route: '/ameacas/a1/editar' },
  )
  return fetchMock
}

describe('EditarAmeacaPage', () => {
  it('carrega a identificação atual e envia a nova', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    let enviado: unknown
    renderEdicao((body) => {
      enviado = body
      return jsonResponse({ ...ameacaTeste, titulo: 'Novo título' })
    })
    const user = userEvent.setup()

    const titulo = await screen.findByLabelText('Título')
    expect(titulo).toHaveValue('Instabilidade em serviço crítico')
    expect(await screen.findByRole('checkbox', { name: 'Tecnologia' })).toBeChecked()

    await user.clear(titulo)
    await user.type(titulo, ' Novo título ')
    await user.clear(screen.getByLabelText('Sistema de referência'))
    await user.type(screen.getByLabelText('Sistema de referência'), 'Time de dados')
    await user.click(screen.getByText('Financeiro'))
    await user.click(screen.getByRole('button', { name: 'Salvar alterações' }))

    expect(await screen.findByText('Dossiê aberto')).toBeInTheDocument()
    expect(enviado).toEqual({
      titulo: 'Novo título',
      descricao: 'Falhas recorrentes.',
      sistemaReferencia: 'Time de dados',
      dominios: ['TECHNOLOGY', 'FINANCIAL'],
    })
  })

  it('não envia sem título', async () => {
    const fetchMock = renderEdicao(() => jsonResponse(ameacaTeste))
    const user = userEvent.setup()

    await user.clear(await screen.findByLabelText('Título'))
    await user.click(screen.getByRole('button', { name: 'Salvar alterações' }))

    expect(screen.getByText('Informe o título.')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/threats/a1', expect.objectContaining({ method: 'PUT' }))
  })

  it('não envia sem sistema de referência', async () => {
    const fetchMock = renderEdicao(() => jsonResponse(ameacaTeste))
    const user = userEvent.setup()

    await user.clear(await screen.findByLabelText('Sistema de referência'))
    await user.click(screen.getByRole('button', { name: 'Salvar alterações' }))

    expect(screen.getByText('Informe o sistema de referência.')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/threats/a1', expect.objectContaining({ method: 'PUT' }))
  })
})
