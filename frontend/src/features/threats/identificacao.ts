import type { Ameaca, IdentificacaoAmeaca } from './api'

/** Estado editável da identificação. String vazia = não informado. */
export type FormIdentificacao = {
  titulo: string
  descricao: string
  sistemaReferencia: string
  dominios: string[]
}

export function identificacaoVazia(): FormIdentificacao {
  return { titulo: '', descricao: '', sistemaReferencia: '', dominios: [] }
}

export function identificacaoDe(ameaca: Ameaca): FormIdentificacao {
  return {
    titulo: ameaca.titulo,
    descricao: ameaca.descricao,
    sistemaReferencia: ameaca.sistemaReferencia ?? '',
    dominios: ameaca.dominios,
  }
}

/** Título e descrição são obrigatórios. */
export function identificacaoValida(form: FormIdentificacao): boolean {
  return Boolean(form.titulo.trim() && form.descricao.trim())
}

export function paraIdentificacao(form: FormIdentificacao): IdentificacaoAmeaca {
  return {
    titulo: form.titulo.trim(),
    descricao: form.descricao.trim(),
    sistemaReferencia: form.sistemaReferencia.trim() || null,
    dominios: form.dominios,
  }
}
