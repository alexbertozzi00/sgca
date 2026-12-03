import type { Metodologia } from '@/features/methodology/api'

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
