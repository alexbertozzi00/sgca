import { type AbaFormulario, ContadorAba } from '@/components/AbasFormulario'

import type { Metodologia } from '../methodology/api'
import { CamposClassificacoes, CamposContexto, CamposPerfil } from './CamposAvaliacao'
import type { RascunhoAvaliacao } from './rascunho'

/** Abas Classificações, Perfil e Contexto de uma avaliação (cadastro e reavaliação). */
export function abasDaAvaliacao(
  metodologia: Metodologia | undefined,
  rascunho: RascunhoAvaliacao,
  onChange: (rascunho: RascunhoAvaliacao) => void,
): AbaFormulario[] {
  const classificadas = Object.values(rascunho.classificacoes).filter((c) => c?.nivel).length
  const pontuadas = Object.values(rascunho.pontuacoes).filter((p) => p?.nota != null).length
  const props = metodologia && { metodologia, rascunho, onChange }

  return [
    {
      valor: 'classificacoes',
      rotulo: (
        <>
          Classificações
          {metodologia && <ContadorAba valor={classificadas} total={metodologia.tiposClassificacao.length} />}
        </>
      ),
      conteudo: props && <CamposClassificacoes {...props} />,
      desabilitada: !props,
      estado: metodologia && classificadas === metodologia.tiposClassificacao.length ? 'concluida' : undefined,
    },
    {
      valor: 'perfil',
      rotulo: (
        <>
          Perfil
          {metodologia && <ContadorAba valor={pontuadas} total={metodologia.atributos.length} />}
        </>
      ),
      conteudo: props && <CamposPerfil {...props} />,
      desabilitada: !props,
      estado: metodologia && pontuadas === metodologia.atributos.length ? 'concluida' : undefined,
    },
    {
      valor: 'contexto',
      rotulo: 'Contexto',
      conteudo: props && <CamposContexto {...props} />,
      desabilitada: !props,
    },
  ]
}
