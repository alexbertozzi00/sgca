import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

import { EscalaNiveisAmeaca } from './EscalaNiveisAmeaca'
import type { ItemCatalogo, Metodologia } from './api'

function Vocabulario({ titulo, itens }: { titulo: string; itens: ItemCatalogo[] }) {
  return (
    <div>
      <h3 className="mb-2 text-sm font-medium text-muted-foreground">{titulo}</h3>
      <ul className="flex flex-wrap gap-1.5">
        {itens.map((item) => (
          <li key={item.codigo} className="rounded-md border px-2 py-0.5 text-sm">
            {item.nome}
          </li>
        ))}
      </ul>
    </div>
  )
}

export function DetalheMetodologia({ metodologia }: { metodologia: Metodologia }) {
  return (
    <div className="grid gap-6">
      <header>
        <p className="font-mono text-xs tracking-widest text-primary">
          {metodologia.codigo} · v{metodologia.versao}
        </p>
        <h1 className="text-2xl font-semibold">{metodologia.nome}</h1>
        <p className="text-sm text-muted-foreground">{metodologia.descricao}</p>
        <p className="text-sm text-muted-foreground">
          Especificação: <code className="font-mono">{metodologia.referenciaEspecificacao}</code>
        </p>
      </header>

      <Card>
        <CardHeader>
          <CardTitle>Escala de ameaças</CardTitle>
          <CardDescription>A ordem permite comparar níveis; não implica distâncias iguais entre eles.</CardDescription>
        </CardHeader>
        <CardContent>
          <EscalaNiveisAmeaca niveis={metodologia.niveisAmeaca} />
        </CardContent>
      </Card>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Perfil dimensional</CardTitle>
            <CardDescription>Notas inteiras; ausência de nota significa indeterminado, não zero.</CardDescription>
          </CardHeader>
          <CardContent>
            <dl className="grid gap-3">
              {metodologia.atributos.map((atributo) => (
                <div key={atributo.codigo} className="grid grid-cols-[1fr_auto] gap-x-3">
                  <dt className="font-medium">{atributo.nome}</dt>
                  <dd className="font-mono text-xs text-muted-foreground">
                    {atributo.notaMinima}–{atributo.notaMaxima}
                  </dd>
                  <dd className="col-span-2 text-sm text-muted-foreground">{atributo.descricao}</dd>
                </div>
              ))}
            </dl>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Contexto e modificadores</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4">
            <Vocabulario titulo="Classificações" itens={metodologia.tiposClassificacao} />
            <Vocabulario titulo="Domínios" itens={metodologia.dominios} />
            <Vocabulario titulo="Contenção" itens={metodologia.contencao} />
            <Vocabulario titulo="Comportamento" itens={metodologia.comportamento} />
            <Vocabulario titulo="Estado da ameaça" itens={metodologia.estadosAmeaca} />
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
