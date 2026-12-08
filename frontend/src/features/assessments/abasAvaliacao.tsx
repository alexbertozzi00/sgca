import { type AbaFormulario, ContadorAba } from '@/components/AbasFormulario'

import type { Metodologia } from '../methodology/api'
import { CamposClassificacoes, CamposContexto, CamposPerfil } from './CamposAvaliacao'
import { avaliacaoValida, type RascunhoAvaliacao } from './rascunho'

/**
 * Abas Classificações, Perfil e Contexto de uma avaliação (cadastro e reavaliação). Natureza e probabilidade ficam
 * em Classificações, que é marcada como pendente quando o envio foi tentado sem elas.
 */
export function abasDaAvaliacao(
  metodologia: Metodologia | undefined,
  rascunho: RascunhoAvaliacao,
  onChange: (rascunho: RascunhoAvaliacao) => void,
  tentouEnviar = false,
): AbaFormulario[] {
  const classificadas = Object.values(rascunho.classificacoes).filter((c) => c?.nivel).length
  const pontuadas = Object.values(rascunho.pontuacoes).filter((p) => p?.nota != null).length
  const props = metodologia && { metodologia, rascunho, onChange, tentouEnviar }
  const pendente = metodologia && tentouEnviar && !avaliacaoValida(metodologia, rascunho)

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
      estado: pendente
        ? 'erro'
        : metodologia && classificadas === metodologia.tiposClassificacao.length && avaliacaoValida(metodologia, rascunho)
          ? 'concluida'
          : undefined,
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
