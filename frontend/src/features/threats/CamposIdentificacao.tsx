import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

import type { ItemCatalogo } from '../methodology/api'
import type { FormIdentificacao } from './identificacao'

type Props = {
  valor: FormIdentificacao
  onChange: (valor: FormIdentificacao) => void
  /** Catálogo de domínios; enquanto carrega, o seletor fica oculto. */
  dominiosDisponiveis: ItemCatalogo[] | undefined
  /** Exibe os erros de campos obrigatórios só depois da primeira tentativa de envio. */
  tentouEnviar: boolean
}

/** Título, descrição, sistema de referência e domínios (cadastro e edição). */
export function CamposIdentificacao({ valor, onChange, dominiosDisponiveis, tentouEnviar }: Props) {
  const tituloInvalido = tentouEnviar && !valor.titulo.trim()
  const descricaoInvalida = tentouEnviar && !valor.descricao.trim()

  function alterar(parcial: Partial<FormIdentificacao>) {
    onChange({ ...valor, ...parcial })
  }

  function alternarDominio(codigo: string) {
    alterar({
      dominios: valor.dominios.includes(codigo)
        ? valor.dominios.filter((d) => d !== codigo)
        : [...valor.dominios, codigo],
    })
  }

  return (
    <>
      <div className="grid gap-2">
        <Label htmlFor="titulo">Título</Label>
        <Input
          id="titulo"
          maxLength={200}
          aria-invalid={tituloInvalido || undefined}
          value={valor.titulo}
          onChange={(e) => alterar({ titulo: e.target.value })}
        />
        {tituloInvalido && <p className="text-xs text-destructive">Informe o título.</p>}
      </div>
      <div className="grid gap-2">
        <Label htmlFor="descricao">Descrição</Label>
        <Textarea
          id="descricao"
          rows={4}
          maxLength={10000}
          aria-invalid={descricaoInvalida || undefined}
          value={valor.descricao}
          onChange={(e) => alterar({ descricao: e.target.value })}
        />
        {descricaoInvalida && <p className="text-xs text-destructive">Informe a descrição.</p>}
      </div>
      <div className="grid gap-2">
        <Label htmlFor="sistema-referencia">Sistema de referência</Label>
        <Input
          id="sistema-referencia"
          maxLength={200}
          placeholder="Organização, projeto, pessoa, operação…"
          value={valor.sistemaReferencia}
          onChange={(e) => alterar({ sistemaReferencia: e.target.value })}
        />
      </div>
      {dominiosDisponiveis && (
        <fieldset className="grid gap-2">
          <legend className="mb-2 text-sm font-medium">Domínios afetados</legend>
          <div className="flex flex-wrap gap-1.5">
            {dominiosDisponiveis.map((d) => (
              <label
                key={d.codigo}
                className="cursor-pointer rounded-md border px-2.5 py-1 text-sm transition-colors hover:bg-accent has-checked:border-primary has-checked:text-primary has-focus-visible:ring-[3px] has-focus-visible:ring-ring/50"
              >
                <input
                  type="checkbox"
                  className="sr-only"
                  checked={valor.dominios.includes(d.codigo)}
                  onChange={() => alternarDominio(d.codigo)}
                />
                {d.nome}
              </label>
            ))}
          </div>
        </fieldset>
      )}
    </>
  )
}
