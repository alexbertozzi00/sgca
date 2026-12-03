import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { metodologiaTeste } from '@/test/fixtures'

import { RadarPerfil } from './RadarPerfil'

const atributos = metodologiaTeste.atributos

describe('RadarPerfil', () => {
  it('preenche a área quando todas as notas são conhecidas, incluindo zero', () => {
    render(<RadarPerfil atributos={atributos} notas={{ IMPACT: 9, SCOPE: 0, URGENCY: 5 }} cor="#D65A46" />)

    expect(screen.getByTestId('radar-area')).toBeInTheDocument()
    expect(screen.getAllByTestId('radar-marcador')).toHaveLength(3)
    expect(screen.queryByText(/Perfil incompleto/)).not.toBeInTheDocument()
  })

  it('não trata nota indeterminada como zero: interrompe o traçado e avisa', () => {
    render(<RadarPerfil atributos={atributos} notas={{ IMPACT: 9, SCOPE: null, URGENCY: 5 }} cor="#D65A46" />)

    expect(screen.queryByTestId('radar-area')).not.toBeInTheDocument()
    expect(screen.getAllByTestId('radar-marcador')).toHaveLength(2)
    // Só o segmento entre Urgência e Impacto; os vizinhos de Abrangência ficam em lacuna.
    expect(screen.getAllByTestId('radar-segmento')).toHaveLength(1)
    expect(screen.getByText(/Perfil incompleto: 1 de 3 atributos indeterminados/)).toBeInTheDocument()
    expect(screen.getByRole('img')).toHaveAccessibleName(/Abrangência: indeterminado/)
  })

  it('indica quando nenhuma nota foi informada', () => {
    render(<RadarPerfil atributos={atributos} notas={{}} cor="#D65A46" />)

    expect(screen.queryByTestId('radar-marcador')).not.toBeInTheDocument()
    expect(screen.getByText(/Nenhuma nota informada/)).toBeInTheDocument()
  })
})
