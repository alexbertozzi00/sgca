import { screen } from '@testing-library/react'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { jsonResponse, renderWithProviders } from '@/test/utils'

import { MethodologyPage } from './MethodologyPage'

const metodologiaSgca = {
  codigo: 'SGCA',
  nome: 'SGCA',
  descricao: 'Escala de dez classes.',
  versao: '0.1',
  status: 'ATIVA',
  referenciaEspecificacao: 'docs/methodology/sgca-v0.1.md',
  niveisAmeaca: [{ codigo: 'RAT', ordem: 1, nome: 'Rato', descricao: 'x', cor: '#92979F' }],
  atributos: [],
  tiposClassificacao: [],
  dominios: [],
  contencao: [],
  comportamento: [],
  estadosAmeaca: [],
  natureza: [],
  probabilidade: [],
}

describe('MethodologyPage', () => {
  it('lista as metodologias e abre a primeira por padrão', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation(async (url: string) => {
        if (url === '/api/v1/methodologies') {
          return jsonResponse([
            { codigo: 'SGCA', nome: 'SGCA', descricao: 'x', versaoAtual: '0.1' },
            { codigo: 'OUTRA', nome: 'Outra', descricao: 'y', versaoAtual: '2.0' },
          ])
        }
        if (url === '/api/v1/methodologies/SGCA') return jsonResponse(metodologiaSgca)
        throw new Error(`URL inesperada: ${url}`)
      }),
    )

    renderWithProviders(
      <Routes>
        <Route path="/metodologias" element={<MethodologyPage />} />
        <Route path="/metodologias/:codigo" element={<MethodologyPage />} />
      </Routes>,
      { route: '/metodologias' },
    )

    expect(await screen.findByRole('heading', { name: 'SGCA' })).toBeInTheDocument()
    const nav = screen.getByRole('navigation', { name: 'Metodologias' })
    expect(nav).toHaveTextContent('SGCA')
    expect(nav).toHaveTextContent('Outra')
    expect(screen.getByText('Rato')).toBeInTheDocument()
  })
})
