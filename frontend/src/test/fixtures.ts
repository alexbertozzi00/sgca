import type { Metodologia } from '@/features/methodology/api'
import type { Ameaca } from '@/features/threats/api'

/** Catálogo reduzido da SGCA para testes. */
export const metodologiaTeste: Metodologia = {
  codigo: 'SGCA',
  nome: 'SGCA',
  descricao: 'Escala de dez classes.',
  versao: '0.1',
  status: 'ATIVA',
  referenciaEspecificacao: 'docs/methodology/sgca-v0.1.md',
  niveisAmeaca: [
    { codigo: 'RAT', ordem: 1, nome: 'Rato', descricao: 'x', cor: '#92979F' },
    { codigo: 'DRAGON', ordem: 7, nome: 'Dragão', descricao: 'x', cor: '#D65A46' },
    { codigo: 'TITAN', ordem: 8, nome: 'Titã', descricao: 'x', cor: '#BC3C49' },
  ],
  atributos: [
    { codigo: 'IMPACT', nome: 'Impacto', descricao: 'x', ordemExibicao: 1, notaMinima: 0, notaMaxima: 10 },
    { codigo: 'SCOPE', nome: 'Abrangência', descricao: 'x', ordemExibicao: 2, notaMinima: 0, notaMaxima: 10 },
    { codigo: 'URGENCY', nome: 'Urgência', descricao: 'x', ordemExibicao: 3, notaMinima: 0, notaMaxima: 10 },
  ],
  tiposClassificacao: [
    { codigo: 'ABSOLUTA', nome: 'Absoluta' },
    { codigo: 'RELATIVA', nome: 'Relativa' },
    { codigo: 'POTENCIAL', nome: 'Potencial' },
  ],
  dominios: [
    { codigo: 'TECHNOLOGY', nome: 'Tecnologia' },
    { codigo: 'FINANCIAL', nome: 'Financeiro' },
  ],
  contencao: [{ codigo: 'DIFFICULT', nome: 'Difícil' }],
  comportamento: [{ codigo: 'PROGRESSIVE', nome: 'Progressivo' }],
  estadosAmeaca: [{ codigo: 'ACTIVE', nome: 'Ativa' }],
}

/** Ameaça ativa avaliada na metodologia de teste (3 atributos). */
export const ameacaTeste: Ameaca = {
  id: 'a1',
  titulo: 'Instabilidade em serviço crítico',
  descricao: 'Falhas recorrentes.',
  sistemaReferencia: 'Operação web',
  dominios: ['TECHNOLOGY'],
  criadoEm: '2026-12-02T12:00:00Z',
  atualizadoEm: '2026-12-02T12:00:00Z',
  arquivadoEm: null,
  avaliacaoAtual: {
    id: 'av1',
    metodologia: 'SGCA',
    versaoMetodologia: '0.1',
    origem: 'MANUAL',
    classificacoes: [
      { tipo: 'ABSOLUTA', nivel: 'DRAGON', justificativa: 'Interrupção sistêmica.' },
      { tipo: 'RELATIVA', nivel: null, justificativa: null },
      { tipo: 'POTENCIAL', nivel: 'TITAN', justificativa: null },
    ],
    pontuacoes: [
      { atributo: 'IMPACT', nota: 9, justificativa: 'Afeta a operação.' },
      { atributo: 'SCOPE', nota: 0, justificativa: null },
      { atributo: 'URGENCY', nota: null, justificativa: null },
    ],
    contencao: 'DIFFICULT',
    comportamento: null,
    estadoAmeaca: 'ACTIVE',
    recursosDisponiveis: null,
    resumo: 'Investigar.',
    incertezas: null,
    criadoEm: '2026-12-02T12:00:00Z',
  },
}
