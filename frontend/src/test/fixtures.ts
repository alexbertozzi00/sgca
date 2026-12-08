import type { Metodologia } from '@/features/methodology/api'
import type { Ameaca } from '@/features/threats/api'

/** Catálogo reduzido da SGCA v0.2 para testes (âncoras só em Impacto). */
export const metodologiaTeste: Metodologia = {
  codigo: 'SGCA',
  nome: 'SGCA',
  descricao: 'Escala de dez classes.',
  versao: '0.2',
  status: 'ATIVA',
  referenciaEspecificacao: 'docs/methodology/sgca-v0.2.md',
  niveisAmeaca: [
    { codigo: 'RAT', ordem: 1, nome: 'Rato', descricao: 'x', cor: '#92979F' },
    {
      codigo: 'DRAGON',
      ordem: 7,
      nome: 'Dragão',
      descricao: 'O sistema como um todo. Recuperação: mobilização total; recuperação incompleta.',
      cor: '#D65A46',
    },
    { codigo: 'TITAN', ordem: 8, nome: 'Titã', descricao: 'x', cor: '#BC3C49' },
  ],
  atributos: [
    {
      codigo: 'IMPACT',
      nome: 'Impacto',
      descricao: 'x',
      ordemExibicao: 1,
      notaMinima: 0,
      notaMaxima: 10,
      ancoras: [
        { nota: 0, descricao: 'Nada é atingido.', exemplo: null },
        { nota: 3, descricao: 'Uma parte importante, inclusive expectativas ou reputação.', exemplo: 'Reprovar na certificação.' },
        { nota: 5, descricao: 'Uma função central.', exemplo: 'Perder o cliente que traz 40% da receita.' },
        { nota: 7, descricao: 'A capacidade de o sistema cumprir seu propósito.', exemplo: null },
        { nota: 10, descricao: 'A existência do sistema.', exemplo: 'Produto descontinuado.' },
      ],
    },
    { codigo: 'SCOPE', nome: 'Abrangência', descricao: 'x', ordemExibicao: 2, notaMinima: 0, notaMaxima: 10, ancoras: [] },
    { codigo: 'URGENCY', nome: 'Urgência', descricao: 'x', ordemExibicao: 3, notaMinima: 0, notaMaxima: 10, ancoras: [] },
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
  natureza: [
    { codigo: 'RISK', nome: 'Risco' },
    { codigo: 'INCIDENT', nome: 'Incidente' },
  ],
  probabilidade: [
    { codigo: 'LIKELY', nome: 'Provável' },
    { codigo: 'UNDETERMINED', nome: 'Indeterminada' },
  ],
}

/** Mesma metodologia na v0.1: sem natureza, probabilidade nem âncoras. */
export const metodologiaV01Teste: Metodologia = {
  ...metodologiaTeste,
  versao: '0.1',
  status: 'DESCONTINUADA',
  referenciaEspecificacao: 'docs/methodology/sgca-v0.1.md',
  atributos: metodologiaTeste.atributos.map((a) => ({ ...a, ancoras: [] })),
  natureza: [],
  probabilidade: [],
}

/** Ameaça ativa avaliada na metodologia de teste (v0.2, 3 atributos), como um risco provável. */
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
    versaoMetodologia: '0.2',
    origem: 'MANUAL',
    tokenAcessoNome: null,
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
    natureza: 'RISK',
    probabilidade: 'LIKELY',
    contencao: 'DIFFICULT',
    comportamento: null,
    estadoAmeaca: 'ACTIVE',
    recursosDisponiveis: null,
    resumo: 'Investigar.',
    incertezas: null,
    criadoEm: '2026-12-02T12:00:00Z',
  },
}
