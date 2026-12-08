import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { metodologiaTeste, metodologiaV01Teste } from '@/test/fixtures'
import { jsonResponse, renderWithProviders } from '@/test/utils'

import { NovaAmeacaPage } from './NovaAmeacaPage'

function stubApi(onPost: (body: unknown) => Response) {
  const fetchMock = vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
    if (url === '/api/v1/methodologies') {
      return jsonResponse([{ codigo: 'SGCA', nome: 'SGCA', descricao: 'x', versaoAtual: '0.2' }])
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
    await user.selectOptions(screen.getByLabelText('Natureza'), 'RISK')
    await user.selectOptions(screen.getByLabelText('Probabilidade'), 'LIKELY')
    await user.selectOptions(screen.getByLabelText('Absoluta'), 'DRAGON')
    // A descrição da classe escolhida aparece junto do seletor.
    expect(screen.getByText(/O sistema como um todo\. Recuperação/)).toBeInTheDocument()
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
    expect(screen.getByText('Risco · probabilidade provável')).toBeInTheDocument()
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
        natureza: 'RISK',
        probabilidade: 'LIKELY',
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
    await user.click(screen.getByRole('tab', { name: /Classificações/ }))
    await user.selectOptions(screen.getByLabelText('Natureza'), 'INCIDENT')
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Nível de ameaça desconhecido: KAIJU')
    expect(screen.getByLabelText('Natureza')).toHaveValue('INCIDENT')
    await user.click(screen.getByRole('tab', { name: /Identificação/ }))
    expect(screen.getByLabelText('Título')).toHaveValue('Ameaça')
  })

  it('exige natureza e, para riscos, probabilidade; incidente não envia probabilidade', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    let enviado: { avaliacao: { natureza: string | null; probabilidade: string | null } } | undefined
    const fetchMock = stubApi((body) => {
      enviado = body as typeof enviado
      return jsonResponse({ id: 'a1' }, 201)
    })
    const user = userEvent.setup()
    renderPagina()

    await user.type(await screen.findByLabelText('Título'), 'Ameaça')
    await user.type(screen.getByLabelText('Descrição'), 'Descrição')
    await user.type(screen.getByLabelText('Sistema de referência'), 'Produto X')
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    // Sem natureza: volta para Classificações, marcada como pendente.
    const abaClassificacoes = screen.getByRole('tab', { name: /Classificações/ })
    expect(abaClassificacoes).toHaveAttribute('aria-selected', 'true')
    expect(abaClassificacoes).toHaveTextContent('(pendente)')
    expect(screen.getByText('Informe se é um risco ou um incidente.')).toBeInTheDocument()
    expect(screen.getByLabelText('Natureza')).toHaveAttribute('aria-invalid', 'true')
    expect(screen.queryByLabelText('Probabilidade')).not.toBeInTheDocument()

    // Risco exige probabilidade.
    await user.selectOptions(screen.getByLabelText('Natureza'), 'RISK')
    expect(screen.getByText(/Informe a probabilidade do risco/)).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/threats', expect.anything())

    // Escolher a probabilidade e depois mudar para incidente: ela some e não é enviada.
    await user.selectOptions(screen.getByLabelText('Probabilidade'), 'UNDETERMINED')
    await user.selectOptions(screen.getByLabelText('Natureza'), 'INCIDENT')
    expect(screen.queryByLabelText('Probabilidade')).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(await screen.findByText('Dossiê aberto')).toBeInTheDocument()
    expect(enviado?.avaliacao).toMatchObject({ natureza: 'INCIDENT', probabilidade: null })
  })

  it('não pede natureza em versões que não a definem', async () => {
    document.cookie = 'XSRF-TOKEN=t'
    let enviado: { avaliacao: { natureza: string | null; probabilidade: string | null } } | undefined
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
        if (url === '/api/v1/methodologies') {
          return jsonResponse([{ codigo: 'SGCA', nome: 'SGCA', descricao: 'x', versaoAtual: '0.1' }])
        }
        if (url === '/api/v1/methodologies/SGCA') return jsonResponse(metodologiaV01Teste)
        if (url === '/api/v1/threats' && init?.method === 'POST') {
          enviado = JSON.parse(init.body as string)
          return jsonResponse({ id: 'a1' }, 201)
        }
        throw new Error(`URL inesperada: ${url}`)
      }),
    )
    const user = userEvent.setup()
    renderPagina()

    await user.type(await screen.findByLabelText('Título'), 'Ameaça')
    await user.type(screen.getByLabelText('Descrição'), 'Descrição')
    await user.type(screen.getByLabelText('Sistema de referência'), 'Produto X')
    await user.click(screen.getByRole('tab', { name: /Classificações/ }))
    expect(screen.queryByLabelText('Natureza')).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Confirmar avaliação' }))

    expect(await screen.findByText('Dossiê aberto')).toBeInTheDocument()
    expect(enviado?.avaliacao).toMatchObject({ natureza: null, probabilidade: null })
  })

  it('mostra a âncora da nota escolhida e as cinco âncoras numa dica', async () => {
    stubApi(() => jsonResponse({ id: 'a1' }, 201))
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

    await user.click(await screen.findByRole('tab', { name: /Perfil/ }))
    await user.click(screen.getByRole('radio', { name: 'Impacto: 5' }))
    const ancoras = screen.getByRole('list', { name: 'Âncoras da nota escolhida' })
    expect(ancoras).toHaveTextContent('5 · Uma função central. Ex.: Perder o cliente que traz 40% da receita.')

    // Nota intermediária: as duas âncoras vizinhas.
    await user.click(screen.getByRole('radio', { name: 'Impacto: 4' }))
    expect(ancoras).toHaveTextContent('Entre as âncoras:')
    expect(ancoras).toHaveTextContent('3 · Uma parte importante')
    expect(ancoras).toHaveTextContent('5 · Uma função central.')

    // Atributo sem âncoras não mostra ajuda.
    await user.click(screen.getByRole('radio', { name: 'Abrangência: 5' }))
    expect(screen.getAllByRole('list', { name: 'Âncoras da nota escolhida' })).toHaveLength(1)
    expect(screen.queryByRole('button', { name: 'Âncoras de Abrangência' })).not.toBeInTheDocument()

    await user.hover(screen.getByRole('button', { name: 'Âncoras de Impacto' }))
    const dica = await screen.findByRole('tooltip')
    expect(dica).toHaveTextContent('0 · Nada é atingido.')
    expect(dica).toHaveTextContent('10 · A existência do sistema.')
  })
})
