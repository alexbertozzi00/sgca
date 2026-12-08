import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

import type { Metodologia } from '../methodology/api'
import { RadarPerfil } from './RadarPerfil'
import { exigeProbabilidade, notasDoRascunho, type RascunhoAvaliacao } from './rascunho'
import { SeloNivel } from './SeloNivel'

/** Prévia lateral do formulário de avaliação: classe absoluta e radar, reagindo ao preenchimento. */
export function PreviaAvaliacao({ metodologia, rascunho }: { metodologia: Metodologia; rascunho: RascunhoAvaliacao }) {
  const nivelAbsoluto = metodologia.niveisAmeaca.find((n) => n.codigo === rascunho.classificacoes.ABSOLUTA?.nivel)
  const natureza = metodologia.natureza.find((n) => n.codigo === rascunho.natureza)
  const probabilidade = exigeProbabilidade(rascunho)
    ? metodologia.probabilidade.find((p) => p.codigo === rascunho.probabilidade)
    : undefined

  return (
    <aside className="lg:sticky lg:top-6">
      <Card>
        <CardHeader>
          <CardTitle>Prévia</CardTitle>
          <CardDescription>Atualizada conforme o preenchimento.</CardDescription>
        </CardHeader>
        <CardContent className="grid gap-4">
          <div className="grid gap-1">
            <span className="text-xs text-muted-foreground">Classificação absoluta</span>
            <SeloNivel nivel={nivelAbsoluto} destaque />
          </div>
          {metodologia.natureza.length > 0 && (
            <div className="grid gap-1">
              <span className="text-xs text-muted-foreground">Natureza</span>
              <span className={natureza ? 'text-sm' : 'text-sm text-muted-foreground italic'}>
                {natureza ? natureza.nome : 'Não informada'}
                {probabilidade && ` · probabilidade ${probabilidade.nome.toLowerCase()}`}
              </span>
            </div>
          )}
          <RadarPerfil
            atributos={metodologia.atributos}
            notas={notasDoRascunho(rascunho)}
            cor={nivelAbsoluto?.cor ?? 'var(--primary)'}
          />
        </CardContent>
      </Card>
    </aside>
  )
}
