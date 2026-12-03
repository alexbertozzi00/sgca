import type { Atributo } from '../methodology/api'

const CENTRO = 180
const RAIO = 110
const RAIO_ROTULO = 124
const ANEIS = [0.2, 0.4, 0.6, 0.8, 1]

type Props = {
  atributos: Atributo[]
  /** Nota por código de atributo; `null`/ausente = indeterminada. */
  notas: Record<string, number | null | undefined>
  justificativas?: Record<string, string | null | undefined>
  /** Cor da classe de destaque (contorno e preenchimento). */
  cor: string
}

function ponto(indice: number, total: number, fracao: number): [number, number] {
  const angulo = -Math.PI / 2 + (2 * Math.PI * indice) / total
  return [CENTRO + Math.cos(angulo) * RAIO * fracao, CENTRO + Math.sin(angulo) * RAIO * fracao]
}

function poligono(total: number, fracao: (i: number) => number): string {
  return Array.from({ length: total }, (_, i) => ponto(i, total, fracao(i)).join(',')).join(' ')
}

/**
 * Radar do perfil dimensional, em SVG próprio. Notas indeterminadas NÃO viram zero:
 * o eixo fica tracejado e o traçado é interrompido (lacuna) nos vizinhos dele.
 */
export function RadarPerfil({ atributos, notas, justificativas = {}, cor }: Props) {
  const total = atributos.length
  if (total < 3) return null

  const fracoes = atributos.map((a) => {
    const nota = notas[a.codigo]
    return nota == null ? null : (nota - a.notaMinima) / (a.notaMaxima - a.notaMinima)
  })
  const conhecidas = fracoes.filter((f) => f !== null).length
  const completo = conhecidas === total
  const escalaUnica = atributos.every((a) => a.notaMinima === atributos[0].notaMinima && a.notaMaxima === atributos[0].notaMaxima)

  const descricao = atributos
    .map((a) => `${a.nome}: ${notas[a.codigo] ?? 'indeterminado'}`)
    .join(', ')

  return (
    <figure className="grid gap-2">
      <svg viewBox="-80 34 520 292" role="img" aria-label={`Radar do perfil — ${descricao}`} className="w-full">
        {ANEIS.map((fracao) => (
          <polygon
            key={fracao}
            points={poligono(total, () => fracao)}
            fill="none"
            stroke="var(--border)"
            strokeWidth={fracao === 1 ? 1.25 : 0.75}
          />
        ))}
        {escalaUnica &&
          ANEIS.map((fracao) => {
            const [x, y] = ponto(0, total, fracao)
            const valor = atributos[0].notaMinima + fracao * (atributos[0].notaMaxima - atributos[0].notaMinima)
            return (
              <text key={fracao} x={x + 4} y={y + 3} fontSize={9} fill="var(--muted-foreground)">
                {Math.round(valor)}
              </text>
            )
          })}

        {atributos.map((a, i) => {
          const [x, y] = ponto(i, total, 1)
          const [lx, ly] = ponto(i, total, RAIO_ROTULO / RAIO)
          const indeterminado = fracoes[i] === null
          const ancora = Math.abs(lx - CENTRO) < 1 ? 'middle' : lx > CENTRO ? 'start' : 'end'
          return (
            <g key={a.codigo}>
              <line
                x1={CENTRO}
                y1={CENTRO}
                x2={x}
                y2={y}
                stroke="var(--border)"
                strokeDasharray={indeterminado ? '3 3' : undefined}
              />
              <text
                x={lx}
                y={ly + 4}
                textAnchor={ancora}
                fontSize={11}
                fill={indeterminado ? 'var(--muted-foreground)' : 'var(--foreground)'}
              >
                {a.nome}
                {indeterminado ? ' (?)' : ''}
              </text>
            </g>
          )
        })}

        {completo ? (
          <polygon
            data-testid="radar-area"
            points={poligono(total, (i) => fracoes[i]!)}
            fill={cor}
            fillOpacity={0.18}
            stroke={cor}
            strokeWidth={2}
            strokeLinejoin="round"
          />
        ) : (
          fracoes.map((fracao, i) => {
            const j = (i + 1) % total
            const proxima = fracoes[j]
            if (fracao === null || proxima === null) return null
            const [x1, y1] = ponto(i, total, fracao)
            const [x2, y2] = ponto(j, total, proxima)
            return (
              <line key={i} data-testid="radar-segmento" x1={x1} y1={y1} x2={x2} y2={y2} stroke={cor} strokeWidth={2} />
            )
          })
        )}

        {atributos.map((a, i) => {
          const fracao = fracoes[i]
          if (fracao === null) return null
          const [x, y] = ponto(i, total, fracao)
          const justificativa = justificativas[a.codigo]
          return (
            <circle key={a.codigo} data-testid="radar-marcador" cx={x} cy={y} r={4} fill={cor} stroke="var(--background)">
              <title>{`${a.nome}: ${notas[a.codigo]}${justificativa ? ` — ${justificativa}` : ''}`}</title>
            </circle>
          )
        })}
      </svg>
      {!completo && (
        <figcaption className="text-center text-xs text-muted-foreground">
          {conhecidas === 0
            ? 'Nenhuma nota informada.'
            : `Perfil incompleto: ${total - conhecidas} de ${total} atributos indeterminados.`}{' '}
          Lacunas não são tratadas como zero.
        </figcaption>
      )}
    </figure>
  )
}
