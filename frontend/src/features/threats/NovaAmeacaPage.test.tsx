import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { metodologiaTeste } from '@/test/fixtures'
import { jsonResponse, renderWithProviders } from '@/test/utils'

import { NovaAmeacaPage } from './NovaAmeacaPage'

function stubApi(onPost: (body: unknown) => Response) {
  const fetchMock = vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
    if (url === '/api/v1/methodologies') {
      return jsonResponse([{ codigo: 'SGCA', nome: 'SGCA', descricao: 'x', versaoAtual: '0.1' }])
    }
    if (url === '/api/v1/methodologies/SGCA') return jsonResponse(metodologiaTeste)
    if (url === '/api/v1/threats' && init?.method === 'POST') return onPost(JSON.parse(init.body as string))
    throw new Error(`URL inesperada: ${url}`)
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

function renderPagina() {
  return renderWithProviders(
    <Routes>
      <Route path="/ameacas/nova" element={<NovaAmeacaPage />} />
      <Route path="/ameacas/:id" element={<p>Dossiê aberto</p>} />
    </Routes>,
    { route: '/ameacas/nova' },
  )
}

describe('NovaAmeacaPage', () => {
  it('envia ameaça e avaliação completas, com indeterminados explícitos, e abre o dossiê', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    let enviado: unknown
    stubApi((body) => {
      enviado = body
      return jsonResponse({ id: 'a1' }, 201)
    })
    const user = userEvent.setup()
    renderPagina()

    await user.type(await screen.findByLabelText('Título'), '  Falha na integração ')
    await user.type(screen.getByLabelText('Descrição'), 'Erros recorrentes.')
    await user.click(screen.getByText('Tecnologia'))
    await user.selectOptions(screen.getByLabelText('Absoluta'), 'DRAGON')
    await user.type(screen.getByLabelText('Justificativa da classificação absoluta'), 'Sistêmica.')
    await user.click(screen.getByRole('radio', { name: 'Impacto: 9' }))
    await user.click(screen.getByRole('radio', { name: 'Abrangência: 0' }))
    await user.selectOptions(screen.getByLabelText('Contenção'), 'DIFFICULT')

    // Prévia reage ao formulário.
    expect(screen.getByText('Dragão')).toBeInTheDocument()
    expect(screen.getAllByTestId('radar-marcador')).toHaveLength(2)

    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(await screen.findByText('Dossiê aberto')).toBeInTheDocument()
    expect(enviado).toEqual({
      titulo: 'Falha na integração',
      descricao: 'Erros recorrentes.',
      sistemaReferencia: null,
      dominios: ['TECHNOLOGY'],
      avaliacao: {
        metodologia: 'SGCA',
        classificacoes: [
          { tipo: 'ABSOLUTA', nivel: 'DRAGON', justificativa: 'Sistêmica.' },
          { tipo: 'RELATIVA', nivel: null, justificativa: null },
          { tipo: 'POTENCIAL', nivel: null, justificativa: null },
        ],
        pontuacoes: [
          { atributo: 'IMPACT', nota: 9, justificativa: null },
          { atributo: 'SCOPE', nota: 0, justificativa: null },
          { atributo: 'URGENCY', nota: null, justificativa: null },
        ],
        contencao: 'DIFFICULT',
        comportamento: null,
        estadoAmeaca: null,
        recursosDisponiveis: null,
        resumo: null,
        incertezas: null,
      },
    })
  })

  it('exige título e descrição antes de enviar', async () => {
    const fetchMock = stubApi(() => jsonResponse({ id: 'a1' }, 201))
    const user = userEvent.setup()
    renderPagina()

    await user.click(await screen.findByRole('button', { name: 'Confirmar avaliação' }))

    expect(screen.getByText('Informe o título.')).toBeInTheDocument()
    expect(screen.getByText('Informe a descrição.')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/threats', expect.anything())
  })

  it('mantém o preenchimento e exibe o erro quando o servidor rejeita', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    stubApi(() => jsonResponse({ status: 400, detail: 'Nível de ameaça desconhecido: KAIJU' }, 400))
    const user = userEvent.setup()
    renderPagina()

    await user.type(await screen.findByLabelText('Título'), 'Ameaça')
    await user.type(screen.getByLabelText('Descrição'), 'Descrição')
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Nível de ameaça desconhecido: KAIJU')
    expect(screen.getByLabelText('Título')).toHaveValue('Ameaça')
  })
})
