import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { ameacaTeste, metodologiaTeste } from '@/test/fixtures'
import { jsonResponse, renderWithProviders } from '@/test/utils'

import { ReavaliarAmeacaPage } from './ReavaliarAmeacaPage'

describe('ReavaliarAmeacaPage', () => {
  it('parte da avaliação atual e registra a nova avaliação', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    let enviado: unknown
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
        if (url === '/api/v1/threats/a1/assessments' && init?.method === 'POST') {
          enviado = JSON.parse(init.body as string)
          return jsonResponse(ameacaTeste.avaliacaoAtual, 201)
        }
        if (url === '/api/v1/threats/a1') return jsonResponse(ameacaTeste)
        if (url === '/api/v1/methodologies') {
          return jsonResponse([{ codigo: 'SGCA', nome: 'SGCA', descricao: 'x', versaoAtual: '0.1' }])
        }
        if (url === '/api/v1/methodologies/SGCA') return jsonResponse(metodologiaTeste)
        throw new Error(`URL inesperada: ${url}`)
      }),
    )
    renderWithProviders(
      <Routes>
        <Route path="/ameacas/:id/reavaliar" element={<ReavaliarAmeacaPage />} />
        <Route path="/ameacas/:id" element={<p>Dossiê aberto</p>} />
      </Routes>,
      { route: '/ameacas/a1/reavaliar' },
    )
    const user = userEvent.setup()

    // Pré-preenchida com a avaliação atual.
    expect(await screen.findByLabelText('Absoluta')).toHaveValue('DRAGON')
    await user.selectOptions(screen.getByLabelText('Absoluta'), 'TITAN')

    await user.click(screen.getByRole('tab', { name: /Perfil/ }))
    expect(screen.getByRole('radio', { name: 'Impacto: 9' })).toBeChecked()
    await user.click(screen.getByRole('radio', { name: 'Urgência: 7' }))

    await user.click(screen.getByRole('button', { name: 'Confirmar reavaliação' }))

    expect(await screen.findByText('Dossiê aberto')).toBeInTheDocument()
    expect(enviado).toEqual({
      metodologia: 'SGCA',
      classificacoes: [
        { tipo: 'ABSOLUTA', nivel: 'TITAN', justificativa: 'Interrupção sistêmica.' },
        { tipo: 'RELATIVA', nivel: null, justificativa: null },
        { tipo: 'POTENCIAL', nivel: 'TITAN', justificativa: null },
      ],
      pontuacoes: [
        { atributo: 'IMPACT', nota: 9, justificativa: 'Afeta a operação.' },
        { atributo: 'SCOPE', nota: 0, justificativa: null },
        { atributo: 'URGENCY', nota: 7, justificativa: null },
      ],
      contencao: 'DIFFICULT',
      comportamento: null,
      estadoAmeaca: 'ACTIVE',
      recursosDisponiveis: null,
      resumo: 'Investigar.',
      incertezas: null,
    })
  })
})
