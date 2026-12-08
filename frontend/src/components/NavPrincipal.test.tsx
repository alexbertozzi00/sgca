import { screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { renderWithProviders } from '@/test/utils'

import { NavPrincipal } from './NavPrincipal'

function renderNav(rota: string) {
  const resultado = renderWithProviders(<NavPrincipal />, { route: rota })
  return {
    ...resultado,
    ameacas: screen.getByRole('link', { name: 'Ameaças' }),
    metodologias: screen.getByRole('link', { name: 'Metodologias' }),
    indicador: () => resultado.container.querySelector('nav > span[aria-hidden]'),
  }
}

describe('NavPrincipal', () => {
  it('marca Ameaças como ativa em rotas filhas', () => {
    const { ameacas, metodologias, indicador } = renderNav('/ameacas/abc')
    expect(screen.getByRole('navigation', { name: 'Principal' })).toBeInTheDocument()
    expect(ameacas).toHaveAttribute('aria-current', 'page')
    expect(metodologias).not.toHaveAttribute('aria-current')
    expect(indicador()).toBeInTheDocument()
  })

  it('marca Metodologias como ativa em /metodologias', () => {
    const { ameacas, metodologias } = renderNav('/metodologias')
    expect(metodologias).toHaveAttribute('aria-current', 'page')
    expect(ameacas).not.toHaveAttribute('aria-current')
  })

  it('não marca nenhum item nem exibe o indicador fora das seções', () => {
    const { ameacas, metodologias, indicador } = renderNav('/outra')
    expect(ameacas).not.toHaveAttribute('aria-current')
    expect(metodologias).not.toHaveAttribute('aria-current')
    expect(indicador()).toBeNull()
  })
})
