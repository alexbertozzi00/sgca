import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

import { ameacaTeste } from '@/test/fixtures'
import { jsonResponse, renderWithProviders } from '@/test/utils'

import { AmeacasPage } from './AmeacasPage'

const ativa = {
  id: 'a1',
  titulo: 'Instabilidade em serviço crítico',
  sistemaReferencia: 'Operação web',
  criadoEm: '2026-12-02T12:00:00Z',
  arquivadoEm: null,
  origemUltimaAvaliacao: 'MANUAL',
}
const doAgente = { ...ativa, id: 'a3', titulo: 'Registrada pelo agente', origemUltimaAvaliacao: 'AGENTE_IA' }
const arquivada = { ...ativa, id: 'a2', titulo: 'Ameaça antiga', arquivadoEm: '2026-12-03T10:00:00Z' }

function renderCentral(route: string) {
  const fetchMock = vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
    const chamada = `${init?.method ?? 'GET'} ${url}`
    if (chamada === 'GET /api/v1/threats') return jsonResponse([ativa, doAgente])
    if (chamada === 'GET /api/v1/threats?arquivadas=true') return jsonResponse([arquivada])
    if (chamada === 'POST /api/v1/threats/a1/archive') {
      return jsonResponse({ ...ameacaTeste, arquivadoEm: '2026-12-08T10:00:00Z' })
    }
    if (chamada === 'DELETE /api/v1/threats/a2') return new Response(null, { status: 204 })
    throw new Error(`Chamada inesperada: ${chamada}`)
  })
  vi.stubGlobal('fetch', fetchMock)
  renderWithProviders(<AmeacasPage />, { route })
  return fetchMock
}

describe('AmeacasPage', () => {
  it('oferece consultar, editar e arquivar em cada ameaça ativa', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    const fetchMock = renderCentral('/ameacas')
    const user = userEvent.setup()

    const linha = (await screen.findByRole('link', { name: ativa.titulo })).closest('li')!
    expect(within(linha).getByRole('link', { name: `Consultar ${ativa.titulo}` })).toHaveAttribute(
      'href',
      '/ameacas/a1',
    )
    expect(within(linha).getByRole('link', { name: `Editar ${ativa.titulo}` })).toHaveAttribute(
      'href',
      '/ameacas/a1/editar',
    )
    expect(within(linha).queryByRole('button', { name: /Excluir/ })).not.toBeInTheDocument()

    await user.click(within(linha).getByRole('button', { name: `Arquivar ${ativa.titulo}` }))

    expect(fetchMock).toHaveBeenCalledWith('/api/v1/threats/a1/archive', expect.objectContaining({ method: 'POST' }))
  })

  it('mostra o selo de agente de IA quando a avaliação atual veio do MCP', async () => {
    renderCentral('/ameacas')

    const linhaDoAgente = (await screen.findByRole('link', { name: doAgente.titulo })).closest('li')!
    expect(within(linhaDoAgente).getByRole('button', { name: 'Agente de IA' })).toBeInTheDocument()
    const linhaManual = screen.getByRole('link', { name: ativa.titulo }).closest('li')!
    expect(within(linhaManual).queryByRole('button', { name: 'Agente de IA' })).not.toBeInTheDocument()
  })

  it('exclui definitivamente uma ameaça arquivada após confirmação', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    const fetchMock = renderCentral('/ameacas?arquivadas=1')
    const user = userEvent.setup()

    const linha = (await screen.findByRole('link', { name: arquivada.titulo })).closest('li')!
    expect(within(linha).queryByRole('link', { name: /Editar/ })).not.toBeInTheDocument()
    expect(within(linha).getByRole('button', { name: `Restaurar ${arquivada.titulo}` })).toBeInTheDocument()

    await user.click(within(linha).getByRole('button', { name: `Excluir definitivamente ${arquivada.titulo}` }))
    const dialogo = await screen.findByRole('alertdialog')
    expect(dialogo).toHaveTextContent(`Excluir “${arquivada.titulo}”?`)
    await user.click(within(dialogo).getByRole('button', { name: 'Excluir' }))

    expect(fetchMock).toHaveBeenCalledWith('/api/v1/threats/a2', expect.objectContaining({ method: 'DELETE' }))
  })
})
