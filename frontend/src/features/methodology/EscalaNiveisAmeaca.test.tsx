import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { EscalaNiveisAmeaca } from './EscalaNiveisAmeaca'

describe('EscalaNiveisAmeaca', () => {
  it('exibe número e nome de cada classe, não apenas a cor', () => {
    render(
      <EscalaNiveisAmeaca
        niveis={[
          { codigo: 'RAT', ordem: 1, nome: 'Rato', descricao: 'Incômodo localizado.', cor: '#92979F' },
          { codigo: 'DRAGON', ordem: 7, nome: 'Dragão', descricao: 'Ameaça sistêmica.', cor: '#D65A46' },
        ]}
      />,
    )

    const itens = screen.getAllByRole('listitem')
    expect(itens).toHaveLength(2)
    expect(itens[0]).toHaveTextContent('01Rato')
    expect(itens[1]).toHaveTextContent('07Dragão')
  })
})
