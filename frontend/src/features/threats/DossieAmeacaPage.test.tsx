import { screen, within } from '@testing-library/react'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { metodologiaTeste } from '@/test/fixtures'
import { jsonResponse, renderWithProviders } from '@/test/utils'

import { DossieAmeacaPage } from './DossieAmeacaPage'

const ameaca = {
  id: 'a1',
  titulo: 'Instabilidade em serviço crítico',
  descricao: 'Falhas recorrentes.',
  sistemaReferencia: 'Operação web',
  dominios: ['TECHNOLOGY'],
  criadoEm: '2026-12-02T12:00:00Z',
  atualizadoEm: '2026-12-02T12:00:00Z',
  avaliacaoAtual: {
    id: 'av1',
    metodologia: 'SGCA',
    versaoMetodologia: '0.1',
    origem: 'MANUAL',
    classificacoes: [
      { tipo: 'ABSOLUTA', nivel: 'DRAGON', justificativa: 'Interrupção sistêmica.' },
      { tipo: 'RELATIVA', nivel: null, justificativa: null },
      { tipo: 'POTENCIAL', nivel: 'TITAN', justificativa: null },
    ],
    pontuacoes: [
      { atributo: 'IMPACT', nota: 9, justificativa: 'Afeta a operação.' },
      { atributo: 'SCOPE', nota: 0, justificativa: null },
      { atributo: 'URGENCY', nota: null, justificativa: null },
    ],
    contencao: 'DIFFICULT',
    comportamento: null,
    estadoAmeaca: 'ACTIVE',
    recursosDisponiveis: null,
    resumo: 'Investigar.',
    incertezas: null,
    criadoEm: '2026-12-02T12:00:00Z',
  },
}

function renderDossie(resposta: Response) {
  vi.stubGlobal(
    'fetch',
    vi.fn().mockImplementation(async (url: string) => {
      if (url === '/api/v1/threats/a1') return resposta
      if (url === '/api/v1/methodologies/SGCA/versions/0.1') return jsonResponse(metodologiaTeste)
      throw new Error(`URL inesperada: ${url}`)
    }),
  )
  renderWithProviders(
    <Routes>
      <Route path="/ameacas/:id" element={<DossieAmeacaPage />} />
    </Routes>,
    { route: '/ameacas/a1' },
  )
}

describe('DossieAmeacaPage', () => {
  it('exibe classificações, perfil e contexto resolvidos pela versão da metodologia', async () => {
    renderDossie(jsonResponse(ameaca))

    expect(await screen.findByRole('heading', { name: 'Instabilidade em serviço crítico' })).toBeInTheDocument()
    expect(screen.getByText(/SGCA v0.1 · Manual/)).toBeInTheDocument()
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

  it('informa quando a ameaça não existe ou pertence a outro operador', async () => {
    renderDossie(jsonResponse({ status: 404, detail: 'Ameaça não encontrada.' }, 404))

    expect(await screen.findByText('Ameaça não encontrada.')).toBeInTheDocument()
  })
})
