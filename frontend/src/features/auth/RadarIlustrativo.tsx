// Radar decorativo da tela de login: perfil fictício de uma ameaça em seis dimensões.
const EIXOS = [
  { rotulo: 'Capacidade', valor: 0.82 },
  { rotulo: 'Intenção', valor: 0.64 },
  { rotulo: 'Alcance', valor: 0.9 },
  { rotulo: 'Persistência', valor: 0.48 },
  { rotulo: 'Impacto', valor: 0.74 },
  { rotulo: 'Exposição', valor: 0.56 },
]

const CENTRO = 170
const RAIO = 110
const ANEIS = [0.25, 0.5, 0.75, 1]
const COR_AMEACA = '#D65A46'

function ponto(indice: number, fracao: number) {
  const angulo = (Math.PI * 2 * indice) / EIXOS.length - Math.PI / 2
  return { x: CENTRO + Math.cos(angulo) * RAIO * fracao, y: CENTRO + Math.sin(angulo) * RAIO * fracao }
}

function poligono(fracoes: number[]) {
  return fracoes.map((f, i) => {
    const { x, y } = ponto(i, f)
    return `${x.toFixed(1)},${y.toFixed(1)}`
  }).join(' ')
}

// `ativo` realça o perfil quando o login é aceito.
export function RadarIlustrativo({ className, ativo = false }: { className?: string; ativo?: boolean }) {
  return (
    <svg
      viewBox="-30 0 400 340"
      className={className}
      role="img"
      aria-label="Ilustração: perfil de uma ameaça em seis dimensões"
    >
      <defs>
        <radialGradient id="radar-fundo">
          <stop offset="0%" stopColor="white" stopOpacity="0.08" />
          <stop offset="100%" stopColor="white" stopOpacity="0" />
        </radialGradient>
        <linearGradient id="radar-varredura" x1="0" y1="0" x2="1" y2="0">
          <stop offset="0%" stopColor="var(--primary)" stopOpacity="0" />
          <stop offset="100%" stopColor="var(--primary)" stopOpacity="0.35" />
        </linearGradient>
      </defs>

      <circle cx={CENTRO} cy={CENTRO} r={RAIO} fill="url(#radar-fundo)" />

      {ANEIS.map((f) => (
        <polygon
          key={f}
          points={poligono(EIXOS.map(() => f))}
          fill="none"
          stroke="white"
          strokeOpacity={f === 1 ? 0.3 : 0.14}
          strokeWidth={1}
        />
      ))}

      {EIXOS.map((_, i) => {
        const { x, y } = ponto(i, 1)
        return <line key={i} x1={CENTRO} y1={CENTRO} x2={x} y2={y} stroke="white" strokeOpacity={0.14} />
      })}

      {/* Varredura do radar: um setor que gira devagar em volta do centro. */}
      <g
        className="animate-spin motion-reduce:hidden"
        style={{ transformOrigin: `${CENTRO}px ${CENTRO}px`, animationDuration: '6s' }}
      >
        <path
          d={`M${CENTRO},${CENTRO} L${CENTRO + RAIO},${CENTRO} A${RAIO},${RAIO} 0 0,0 ${(CENTRO + Math.cos(-Math.PI / 4) * RAIO).toFixed(1)},${(CENTRO + Math.sin(-Math.PI / 4) * RAIO).toFixed(1)} Z`}
          fill="url(#radar-varredura)"
        />
      </g>

      <polygon
        points={poligono(EIXOS.map((e) => e.valor))}
        fill={COR_AMEACA}
        style={{ fillOpacity: ativo ? 0.55 : 0.28, transition: 'fill-opacity 200ms ease-out' }}
        stroke={COR_AMEACA}
        strokeWidth={2}
        strokeLinejoin="round"
      />

      {EIXOS.map((e, i) => {
        const { x, y } = ponto(i, e.valor)
        return <circle key={e.rotulo} cx={x} cy={y} r={4} fill={COR_AMEACA} stroke="oklch(0.16 0.012 250)" strokeWidth={2} />
      })}

      {EIXOS.map((e, i) => {
        const { x, y } = ponto(i, 1.2)
        const ancora = Math.abs(x - CENTRO) < 1 ? 'middle' : x > CENTRO ? 'start' : 'end'
        return (
          <text
            key={e.rotulo}
            x={x}
            y={y}
            textAnchor={ancora}
            dominantBaseline="middle"
            fill="white"
            fillOpacity={0.75}
            fontSize={12}
            fontFamily="var(--font-mono)"
            letterSpacing="0.08em"
          >
            {e.rotulo.toUpperCase()}
          </text>
        )
      })}
    </svg>
  )
}
