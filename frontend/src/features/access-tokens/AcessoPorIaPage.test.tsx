import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

import { jsonResponse, renderWithProviders } from '@/test/utils'

import { AcessoPorIaPage } from './AcessoPorIaPage'
import type { TokenAcesso } from './api'

const usado: TokenAcesso = {
  id: 't1',
  nome: 'Claude Code',
  prefixo: 'sgca_ab12cdE',
  criadoEm: '2026-12-02T12:00:00Z',
  ultimoUsoEm: '2026-12-05T15:30:00Z',
}
const nuncaUsado: TokenAcesso = { ...usado, id: 't2', nome: 'Claude Desktop', prefixo: 'sgca_zz99xyW', ultimoUsoEm: null }
const TOKEN = 'sgca_ab12cdEfGhIjKlMnOpQrStUvWxYz0123456789-_abc'

/** API simulada com estado: a lista reflete criação e revogação. */
function mockarApi(iniciais: TokenAcesso[]) {
  document.cookie = 'XSRF-TOKEN=t'
  let tokens = [...iniciais]
  const fetchMock = vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
    const chamada = `${init?.method ?? 'GET'} ${url}`
    if (chamada === 'GET /api/v1/access-tokens') return jsonResponse(tokens)
    if (chamada === 'POST /api/v1/access-tokens') {
      const { nome } = JSON.parse(init!.body as string) as { nome: string }
      const criado = { id: 't3', nome, prefixo: TOKEN.slice(0, 12), criadoEm: '2026-12-08T10:00:00Z' }
      tokens = [{ ...criado, ultimoUsoEm: null }, ...tokens]
      return jsonResponse({ ...criado, token: TOKEN }, 201)
    }
    if (chamada.startsWith('DELETE /api/v1/access-tokens/')) {
      const id = url.split('/').pop()
      tokens = tokens.filter((t) => t.id !== id)
      return new Response(null, { status: 204 })
    }
    throw new Error(`Chamada inesperada: ${chamada}`)
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('AcessoPorIaPage', () => {
  it('lista os tokens com prefixo, criação e último uso', async () => {
    mockarApi([usado, nuncaUsado])
    renderWithProviders(<AcessoPorIaPage />)

    const itens = await screen.findAllByRole('listitem')
    expect(itens).toHaveLength(2)
    expect(itens[0]).toHaveTextContent('Claude Code')
    expect(itens[0]).toHaveTextContent('sgca_ab12cdE…')
    expect(itens[0]).toHaveTextContent('Criado em 02/12/2026')
    expect(itens[0]).toHaveTextContent('Último uso em 05/12/2026')
    expect(itens[1]).toHaveTextContent('Claude Desktop')
    expect(itens[1]).toHaveTextContent('Nunca usado')
  })

  it('explica para que servem os tokens quando não há nenhum', async () => {
    mockarApi([])
    renderWithProviders(<AcessoPorIaPage />)

    expect(await screen.findByText(/Nenhum token criado/)).toHaveTextContent('Claude Code')
  })

  it('cria um token e o mostra uma única vez, com o comando do Claude Code', async () => {
    const fetchMock = mockarApi([usado])
    const user = userEvent.setup()
    renderWithProviders(<AcessoPorIaPage />)

    const criar = await screen.findByRole('button', { name: 'Criar token' })
    expect(criar).toBeDisabled()
    await user.type(screen.getByLabelText('Nome do token'), '  Notebook  ')
    await user.click(criar)

    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/access-tokens',
      expect.objectContaining({ method: 'POST', body: JSON.stringify({ nome: 'Notebook' }) }),
    )
    expect(await screen.findByText('Token “Notebook” criado')).toBeInTheDocument()
    expect(screen.getByText(/não será exibido novamente/)).toBeInTheDocument()
    expect(screen.getByLabelText('Token')).toHaveTextContent(TOKEN)
    const comando = `claude mcp add --transport http sgca ${window.location.origin}/mcp --header "Authorization: Bearer ${TOKEN}"`
    expect(screen.getByLabelText('Comando para o Claude Code')).toHaveTextContent(comando)

    await user.click(screen.getByRole('button', { name: 'Copiar comando' }))
    expect(await navigator.clipboard.readText()).toBe(comando)
    await user.click(screen.getByRole('button', { name: 'Copiar token' }))
    expect(await navigator.clipboard.readText()).toBe(TOKEN)

    // A lista passa a ter o novo token, só com o prefixo.
    expect(await screen.findByText('Notebook')).toBeInTheDocument()

    // Fechado o painel, o token não aparece mais em lugar nenhum.
    await user.click(screen.getByRole('button', { name: 'Concluído' }))
    expect(screen.queryByText(TOKEN, { exact: false })).not.toBeInTheDocument()
    expect(screen.getByLabelText('Nome do token')).toHaveValue('')
  })

  it('revoga um token após confirmação e atualiza a lista', async () => {
    const fetchMock = mockarApi([usado, nuncaUsado])
    const user = userEvent.setup()
    renderWithProviders(<AcessoPorIaPage />)

    const linha = (await screen.findByText('Claude Code')).closest('li')!
    await user.click(within(linha).getByRole('button', { name: 'Revogar' }))
    const dialogo = await screen.findByRole('alertdialog')
    expect(dialogo).toHaveTextContent('Revogar “Claude Code”?')
    expect(fetchMock).not.toHaveBeenCalledWith(expect.stringContaining('/t1'), expect.anything())
    await user.click(within(dialogo).getByRole('button', { name: 'Revogar' }))

    expect(fetchMock).toHaveBeenCalledWith('/api/v1/access-tokens/t1', expect.objectContaining({ method: 'DELETE' }))
    await vi.waitFor(() => expect(screen.queryByText('Claude Code')).not.toBeInTheDocument())
    expect(screen.getByText('Claude Desktop')).toBeInTheDocument()
  })
})
