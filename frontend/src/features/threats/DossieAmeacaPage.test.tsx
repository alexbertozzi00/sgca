import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { ameacaTeste as ameaca, metodologiaTeste, metodologiaV01Teste } from '@/test/fixtures'
import { jsonResponse, renderWithProviders } from '@/test/utils'

import { DossieAmeacaPage } from './DossieAmeacaPage'

function renderDossie(resposta: Response, acoes: Record<string, () => Response> = {}) {
  const fetchMock = vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
    const acao = acoes[`${init?.method ?? 'GET'} ${url}`]
    if (acao) return acao()
    if (url === '/api/v1/threats/a1') return resposta
    if (url === '/api/v1/methodologies/SGCA/versions/0.2') return jsonResponse(metodologiaTeste)
    if (url === '/api/v1/methodologies/SGCA/versions/0.1') return jsonResponse(metodologiaV01Teste)
    throw new Error(`URL inesperada: ${url}`)
  })
  vi.stubGlobal('fetch', fetchMock)
  renderWithProviders(
    <Routes>
      <Route path="/ameacas/:id" element={<DossieAmeacaPage />} />
      <Route path="/ameacas" element={<p>Central aberta</p>} />
    </Routes>,
    { route: '/ameacas/a1' },
  )
  return fetchMock
}

describe('DossieAmeacaPage', () => {
  it('exibe classificações, perfil e contexto resolvidos pela versão da metodologia', async () => {
    renderDossie(jsonResponse(ameaca))

    expect(await screen.findByRole('heading', { name: 'Instabilidade em serviço crítico' })).toBeInTheDocument()
    expect(screen.getByText(/SGCA v0.2 · Manual/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Agente de IA' })).not.toBeInTheDocument()
    expect(within(screen.getByRole('list', { name: 'Domínios afetados' })).getByText('Tecnologia')).toBeInTheDocument()

    const classificacoes = screen.getByRole('region', { name: 'Classificações' })
    expect(classificacoes).toHaveTextContent('07Dragão')
    expect(classificacoes).toHaveTextContent('Indeterminada')
    expect(classificacoes).toHaveTextContent('08Titã')

    expect(screen.getByText('Indeterminado')).toBeInTheDocument()
    expect(screen.getByText('Afeta a operação.')).toBeInTheDocument()
    expect(screen.getByText('Difícil')).toBeInTheDocument()
    expect(screen.getByText('Ativa')).toBeInTheDocument()
    expect(screen.getByText(/Perfil incompleto: 1 de 3/)).toBeInTheDocument()
  })

  it('avaliação gravada por agente de IA mostra o selo, com o token usado e a dica', async () => {
    // O posicionamento da dica (Radix) mede o conteúdo; o jsdom não tem ResizeObserver.
    vi.stubGlobal(
      'ResizeObserver',
      class {
        observe() {}
        unobserve() {}
        disconnect() {}
      },
    )
    const user = userEvent.setup()
    renderDossie(
      jsonResponse({
        ...ameaca,
        avaliacaoAtual: { ...ameaca.avaliacaoAtual!, origem: 'AGENTE_IA', tokenAcessoNome: 'Claude Code' },
      }),
    )

    const selo = await screen.findByRole('button', { name: 'Agente de IA' })
    expect(selo.closest('p')).toHaveTextContent('SGCA v0.2 · Agente de IA via Claude Code')
    await user.hover(selo)
    expect(await screen.findByRole('tooltip')).toHaveTextContent(/não revisada dentro do SGCA.*Assistida por IA/)
  })

  it('selo de agente de IA sem o token quando ele foi revogado', async () => {
    renderDossie(
      jsonResponse({ ...ameaca, avaliacaoAtual: { ...ameaca.avaliacaoAtual!, origem: 'AGENTE_IA', tokenAcessoNome: null } }),
    )

    const selo = await screen.findByRole('button', { name: 'Agente de IA' })
    expect(selo.closest('p')).not.toHaveTextContent('via')
  })

  it('mostra natureza e probabilidade de um risco', async () => {
    renderDossie(jsonResponse(ameaca))
    const natureza = await screen.findByRole('region', { name: 'Natureza e probabilidade' })
    expect(natureza).toHaveTextContent('NaturezaRisco')
    expect(natureza).toHaveTextContent('ProbabilidadeProvável')
  })

  it('omite a probabilidade de um incidente', async () => {
    renderDossie(
      jsonResponse({ ...ameaca, avaliacaoAtual: { ...ameaca.avaliacaoAtual!, natureza: 'INCIDENT', probabilidade: null } }),
    )
    const natureza = await screen.findByRole('region', { name: 'Natureza e probabilidade' })
    expect(natureza).toHaveTextContent('NaturezaIncidente')
    expect(natureza).not.toHaveTextContent('Probabilidade')
  })

  it('avaliação antiga (v0.1) continua sendo exibida, sem natureza', async () => {
    renderDossie(
      jsonResponse({
        ...ameaca,
        avaliacaoAtual: { ...ameaca.avaliacaoAtual!, versaoMetodologia: '0.1', natureza: null, probabilidade: null },
      }),
    )
    expect(await screen.findByText(/SGCA v0.1 · Manual/)).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Classificações' })).toHaveTextContent('07Dragão')
    expect(screen.queryByRole('region', { name: 'Natureza e probabilidade' })).not.toBeInTheDocument()
  })

  it('oferece editar e reavaliar e arquiva a ameaça ativa', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    const arquivada = { ...ameaca, arquivadoEm: '2026-12-03T10:00:00Z' }
    const fetchMock = renderDossie(jsonResponse(ameaca), {
      'POST /api/v1/threats/a1/archive': () => jsonResponse(arquivada),
    })
    const user = userEvent.setup()

    expect(await screen.findByRole('link', { name: /Editar/ })).toHaveAttribute('href', '/ameacas/a1/editar')
    expect(screen.getByRole('link', { name: /Reavaliar/ })).toHaveAttribute('href', '/ameacas/a1/reavaliar')

    await user.click(screen.getByRole('button', { name: /Arquivar/ }))

    expect(await screen.findByText(/Arquivada em/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Restaurar/ })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: /Editar/ })).not.toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/threats/a1/archive', expect.objectContaining({ method: 'POST' }))
  })

  it('exclui definitivamente a ameaça arquivada só após confirmação', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    const fetchMock = renderDossie(jsonResponse({ ...ameaca, arquivadoEm: '2026-12-03T10:00:00Z' }), {
      'DELETE /api/v1/threats/a1': () => new Response(null, { status: 204 }),
    })
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: /Excluir definitivamente/ }))
    const dialogo = await screen.findByRole('alertdialog')
    expect(dialogo).toHaveTextContent('todas as suas avaliações serão apagadas permanentemente')

    await user.click(within(dialogo).getByRole('button', { name: 'Cancelar' }))
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/threats/a1', expect.objectContaining({ method: 'DELETE' }))

    await user.click(screen.getByRole('button', { name: /Excluir definitivamente/ }))
    await user.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Excluir' }))

    expect(await screen.findByText('Central aberta')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/threats/a1', expect.objectContaining({ method: 'DELETE' }))
  })

  it('informa quando a ameaça não existe ou pertence a outro operador', async () => {
    renderDossie(jsonResponse({ status: 404, detail: 'Ameaça não encontrada.' }, 404))

    expect(await screen.findByText('Ameaça não encontrada.')).toBeInTheDocument()
  })
})
