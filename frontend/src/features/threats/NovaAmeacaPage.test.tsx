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
    await user.type(screen.getByLabelText('Sistema de referência'), ' Plataforma de pagamentos ')
    await user.click(screen.getByText('Tecnologia'))

    await user.click(screen.getByRole('tab', { name: /Classificações/ }))
    await user.selectOptions(screen.getByLabelText('Absoluta'), 'DRAGON')
    await user.type(screen.getByLabelText('Justificativa da classificação absoluta'), 'Sistêmica.')
    expect(screen.getByRole('tab', { name: /Classificações/ })).toHaveTextContent('1/3')

    await user.click(screen.getByRole('tab', { name: /Perfil/ }))
    await user.click(screen.getByRole('radio', { name: 'Impacto: 9' }))
    await user.click(screen.getByRole('radio', { name: 'Abrangência: 0' }))
    expect(screen.getByRole('tab', { name: /Perfil/ })).toHaveTextContent('2/3')

    await user.click(screen.getByRole('tab', { name: /Contexto/ }))
    await user.selectOptions(screen.getByLabelText('Contenção'), 'DIFFICULT')

    // Trocar de aba não perde o que já foi preenchido.
    await user.click(screen.getByRole('tab', { name: /Identificação/ }))
    expect(screen.getByLabelText('Título')).toHaveValue('  Falha na integração ')

    // Prévia reage ao formulário.
    expect(screen.getByText('Dragão')).toBeInTheDocument()
    expect(screen.getAllByTestId('radar-marcador')).toHaveLength(2)

    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(await screen.findByText('Dossiê aberto')).toBeInTheDocument()
    expect(enviado).toEqual({
      titulo: 'Falha na integração',
      descricao: 'Erros recorrentes.',
      sistemaReferencia: 'Plataforma de pagamentos',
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

  it('exige título, descrição e sistema de referência antes de enviar', async () => {
    const fetchMock = stubApi(() => jsonResponse({ id: 'a1' }, 201))
    const user = userEvent.setup()
    renderPagina()

    await user.click(await screen.findByRole('button', { name: 'Confirmar avaliação' }))

    expect(screen.getByText('Informe o título.')).toBeInTheDocument()
    expect(screen.getByText('Informe a descrição.')).toBeInTheDocument()
    expect(screen.getByText('Informe o sistema de referência.')).toBeInTheDocument()
    expect(screen.getByLabelText('Sistema de referência')).toHaveAttribute('aria-invalid', 'true')
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/threats', expect.anything())
  })

  it('não envia sem sistema de referência mesmo com título e descrição', async () => {
    const fetchMock = stubApi(() => jsonResponse({ id: 'a1' }, 201))
    const user = userEvent.setup()
    renderPagina()

    await user.type(await screen.findByLabelText('Título'), 'Ameaça')
    await user.type(screen.getByLabelText('Descrição'), 'Descrição')
    await user.type(screen.getByLabelText('Sistema de referência'), '   ')
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(screen.getByText('Informe o sistema de referência.')).toBeInTheDocument()
    expect(screen.queryByText('Informe o título.')).not.toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/threats', expect.anything())
  })

  it('explica o sistema de referência em uma dica acessível pelo teclado', async () => {
    stubApi(() => jsonResponse({ id: 'a1' }, 201))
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
    renderPagina()

    await user.click(await screen.findByLabelText('Sistema de referência'))
    await user.tab({ shift: true })
    expect(screen.getByRole('button', { name: 'Sobre o sistema de referência' })).toHaveFocus()

    expect(await screen.findByRole('tooltip')).toHaveTextContent(/Estrutura afetada: o que essa ameaça pode atingir/)
  })

  it('volta para a aba de identificação quando falta título ou descrição', async () => {
    const fetchMock = stubApi(() => jsonResponse({ id: 'a1' }, 201))
    const user = userEvent.setup()
    renderPagina()

    await user.click(await screen.findByRole('tab', { name: /Perfil/ }))
    await user.click(screen.getByRole('radio', { name: 'Impacto: 9' }))
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(screen.getByRole('tab', { name: /Identificação/ })).toHaveAttribute('aria-selected', 'true')
    expect(screen.getByText('Informe o título.')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/threats', expect.anything())
  })

  it('navega entre as abas pelos botões Anterior e Próxima', async () => {
    stubApi(() => jsonResponse({ id: 'a1' }, 201))
    const user = userEvent.setup()
    renderPagina()

    await screen.findByLabelText('Título')
    expect(screen.queryByRole('button', { name: /Anterior/ })).not.toBeInTheDocument()

    for (const aba of [/Classificações/, /Perfil/, /Contexto/]) {
      await user.click(screen.getByRole('button', { name: /Próxima/ }))
      expect(screen.getByRole('tab', { name: aba })).toHaveAttribute('aria-selected', 'true')
    }
    expect(screen.queryByRole('button', { name: /Próxima/ })).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Anterior/ }))
    expect(screen.getByRole('tab', { name: /Perfil/ })).toHaveAttribute('aria-selected', 'true')
  })

  it('mantém o preenchimento e exibe o erro quando o servidor rejeita', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    stubApi(() => jsonResponse({ status: 400, detail: 'Nível de ameaça desconhecido: KAIJU' }, 400))
    const user = userEvent.setup()
    renderPagina()

    await user.type(await screen.findByLabelText('Título'), 'Ameaça')
    await user.type(screen.getByLabelText('Descrição'), 'Descrição')
    await user.type(screen.getByLabelText('Sistema de referência'), 'Produto X')
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Nível de ameaça desconhecido: KAIJU')
    expect(screen.getByLabelText('Título')).toHaveValue('Ameaça')
  })
})
