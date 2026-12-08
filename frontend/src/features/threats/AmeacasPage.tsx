import { Archive, ArchiveRestore, Eye, Pencil, Plus, Trash2 } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'

import { Button } from '@/components/ui/button'
import { cn, formatarDataHora } from '@/lib/utils'

import { SeloAgenteIa } from '../assessments/SeloAgenteIa'
import { type AmeacaResumo, useAmeacas, useArquivarAmeaca, useExcluirAmeaca } from './api'
import { ConfirmarExclusao } from './ConfirmarExclusao'

/** Central de ameaças: ativas ou arquivadas (busca, filtros e paginação na fase 4). */
export function AmeacasPage() {
  const [parametros] = useSearchParams()
  const arquivadas = parametros.get('arquivadas') === '1'
  const ameacas = useAmeacas(arquivadas)

  return (
    <div className="grid gap-6">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="font-mono text-xs tracking-widest text-primary">CENTRAL</p>
          <h1 className="text-2xl font-semibold">Ameaças</h1>
        </div>
        <Button asChild>
          <Link to="/ameacas/nova">
            <Plus /> Nova ameaça
          </Link>
        </Button>
      </header>

      <nav aria-label="Situação das ameaças" className="flex w-fit gap-1 rounded-lg border bg-card p-1 text-sm">
        {[
          { rotulo: 'Ativas', para: '/ameacas', ativo: !arquivadas },
          { rotulo: 'Arquivadas', para: '/ameacas?arquivadas=1', ativo: arquivadas },
        ].map((item) => (
          <Link
            key={item.rotulo}
            to={item.para}
            aria-current={item.ativo ? 'page' : undefined}
            className={cn(
              'rounded-md px-3 py-1 font-medium text-muted-foreground transition-colors hover:text-foreground',
              item.ativo && 'bg-accent text-foreground',
            )}
          >
            {item.rotulo}
          </Link>
        ))}
      </nav>

      {ameacas.isPending && <p className="text-sm text-muted-foreground">Carregando ameaças…</p>}
      {ameacas.isError && <p className="text-sm text-destructive">Não foi possível carregar as ameaças.</p>}
      {ameacas.data?.length === 0 && (
        <p className="rounded-lg border border-dashed p-8 text-center text-sm text-muted-foreground">
          {arquivadas
            ? 'Nenhuma ameaça arquivada.'
            : 'Nenhuma ameaça registrada. Comece pelo cadastro de uma nova ameaça.'}
        </p>
      )}
      {ameacas.data && ameacas.data.length > 0 && (
        <ul className="grid gap-2">
          {ameacas.data.map((ameaca) => (
            <ItemAmeaca key={ameaca.id} ameaca={ameaca} />
          ))}
        </ul>
      )}
    </div>
  )
}

/**
 * Linha da central com ações rápidas. Ativa: consultar, editar e arquivar (a exclusão definitiva exige
 * arquivar antes). Arquivada: consultar, restaurar e excluir definitivamente, com confirmação.
 */
function ItemAmeaca({ ameaca }: { ameaca: AmeacaResumo }) {
  const arquivar = useArquivarAmeaca(ameaca.id)
  const excluir = useExcluirAmeaca(ameaca.id)
  const erro = arquivar.error ?? excluir.error
  const ocupado = arquivar.isPending || excluir.isPending
  const dossie = `/ameacas/${ameaca.id}`

  return (
    <li
      className={cn(
        'grid gap-1 rounded-lg border bg-card px-4 py-2 transition-colors hover:border-primary/60',
        ameaca.arquivadoEm && 'text-muted-foreground',
      )}
    >
      <div className="flex flex-wrap items-center gap-x-4 gap-y-1">
        <Link to={dossie} className="min-w-0 flex-1 py-1 font-medium hover:underline">
          {ameaca.titulo}
        </Link>
        {ameaca.origemUltimaAvaliacao === 'AGENTE_IA' && <SeloAgenteIa />}
        <span className="text-xs text-muted-foreground">
          {ameaca.sistemaReferencia} ·{' '}
          {ameaca.arquivadoEm
            ? `Arquivada em ${formatarDataHora(ameaca.arquivadoEm)}`
            : formatarDataHora(ameaca.criadoEm)}
        </span>
        <div className="flex gap-0.5">
          <AcaoIcone rotulo={`Consultar ${ameaca.titulo}`} dica="Consultar" para={dossie}>
            <Eye />
          </AcaoIcone>
          {ameaca.arquivadoEm ? (
            <>
              <AcaoIcone
                rotulo={`Restaurar ${ameaca.titulo}`}
                dica="Restaurar"
                desabilitado={ocupado}
                onClick={() => arquivar.mutate(false)}
              >
                <ArchiveRestore />
              </AcaoIcone>
              <ConfirmarExclusao titulo={ameaca.titulo} onConfirmar={() => excluir.mutate()}>
                <Button
                  variant="ghost"
                  size="icon"
                  className="text-destructive hover:text-destructive"
                  aria-label={`Excluir definitivamente ${ameaca.titulo}`}
                  title="Excluir definitivamente"
                  disabled={ocupado}
                >
                  <Trash2 />
                </Button>
              </ConfirmarExclusao>
            </>
          ) : (
            <>
              <AcaoIcone rotulo={`Editar ${ameaca.titulo}`} dica="Editar" para={`${dossie}/editar`}>
                <Pencil />
              </AcaoIcone>
              <AcaoIcone
                rotulo={`Arquivar ${ameaca.titulo}`}
                dica="Arquivar (para excluir definitivamente, arquive antes)"
                desabilitado={ocupado}
                onClick={() => arquivar.mutate(true)}
              >
                <Archive />
              </AcaoIcone>
            </>
          )}
        </div>
      </div>
      {erro && <p className="text-xs text-destructive">Não foi possível concluir a ação: {erro.message}</p>}
    </li>
  )
}

/** Botão só com ícone: link (`para`) ou ação (`onClick`). O rótulo acessível inclui o nome da ameaça. */
function AcaoIcone({
  rotulo,
  dica,
  para,
  onClick,
  desabilitado,
  children,
}: {
  rotulo: string
  dica: string
  para?: string
  onClick?: () => void
  desabilitado?: boolean
  children: ReactNode
}) {
  if (para) {
    return (
      <Button variant="ghost" size="icon" asChild>
        <Link to={para} aria-label={rotulo} title={dica}>
          {children}
        </Link>
      </Button>
    )
  }
  return (
    <Button variant="ghost" size="icon" aria-label={rotulo} title={dica} disabled={desabilitado} onClick={onClick}>
      {children}
    </Button>
  )
}
