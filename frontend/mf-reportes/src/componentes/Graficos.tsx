import type { PuntoSerie } from '../tipos';

/**
 * Graficos construidos con SVG y CSS puros.
 *
 * Se evita a proposito una libreria de graficos: los cuatro reportes del
 * alcance son series simples, y mantener el remote sin dependencias pesadas
 * es coherente con el objetivo de que cada microfrontend se despliegue solo.
 */

interface PropsBarras {
  datos: { etiqueta: string; valor: number; sufijo?: string }[];
  alterna?: boolean;
  /** Valor que representa la barra completa; por defecto, el maximo de la serie. */
  maximo?: number;
}

export function BarrasHorizontales({ datos, alterna, maximo }: PropsBarras) {
  if (datos.length === 0) {
    return <div className="vacio">Sin datos en el periodo seleccionado.</div>;
  }
  const tope = maximo ?? Math.max(...datos.map((d) => d.valor), 1);

  // Con un tope absoluto (por ejemplo 100%) los valores pequenos daban una
  // barra de cero pixeles y la fila parecia vacia. Se les reserva un minimo
  // visible: la cifra exacta sigue estando en la etiqueta de la derecha.
  const ancho = (valor: number) => {
    if (valor <= 0 || tope <= 0) return 0;
    return Math.min(100, Math.max(2, (valor / tope) * 100));
  };

  return (
    <div>
      {datos.map((dato) => (
        <div className="barra-fila" key={dato.etiqueta}>
          <span className="barra-etiqueta" title={dato.etiqueta}>
            {dato.etiqueta}
          </span>
          <span className="barra-pista">
            <span
              className={`barra-relleno${alterna ? ' alterna' : ''}`}
              style={{ width: `${ancho(dato.valor)}%` }}
            />
          </span>
          <span className="barra-valor">
            {dato.valor}
            {dato.sufijo ?? ''}
          </span>
        </div>
      ))}
    </div>
  );
}

/**
 * Serie temporal de reservas y cancelaciones por dia.
 *
 * Cada dia se dibuja como una columna apilada: reservas efectivas abajo y
 * cancelaciones encima, para que se lea de un vistazo el volumen total y
 * que parte se perdio.
 */
export function ColumnasPorDia({ datos }: { datos: PuntoSerie[] }) {
  if (datos.length === 0) {
    return <div className="vacio">No se registraron reservas en el periodo.</div>;
  }

  const ANCHO = 720;
  const ALTO = 190;
  const MARGEN_INF = 26;
  const tope = Math.max(...datos.map((d) => d.reservas + d.cancelaciones), 1);
  const anchoColumna = ANCHO / datos.length;
  const anchoBarra = Math.max(3, Math.min(26, anchoColumna * 0.62));
  // Con periodos largos las etiquetas se solapan: se muestra una de cada n.
  const paso = Math.ceil(datos.length / 12);

  return (
    <div style={{ overflowX: 'auto' }}>
      <svg
        viewBox={`0 0 ${ANCHO} ${ALTO}`}
        width="100%"
        height={ALTO}
        role="img"
        aria-label="Reservas y cancelaciones por dia"
        style={{ minWidth: 460 }}
      >
        {[0, 0.5, 1].map((proporcion) => {
          const y = (ALTO - MARGEN_INF) * (1 - proporcion);
          return (
            <g key={proporcion}>
              <line x1={0} y1={y} x2={ANCHO} y2={y} stroke="#dde1e9" strokeWidth={1} />
              <text x={2} y={y - 3} fontSize={9} fill="#949ba8">
                {Math.round(tope * proporcion)}
              </text>
            </g>
          );
        })}

        {datos.map((dato, indice) => {
          const alturaUtil = ALTO - MARGEN_INF;
          const alturaReservas = (dato.reservas / tope) * alturaUtil;
          const alturaCancelaciones = (dato.cancelaciones / tope) * alturaUtil;
          const x = indice * anchoColumna + (anchoColumna - anchoBarra) / 2;

          return (
            <g key={dato.fecha}>
              <title>
                {dato.fecha}: {dato.reservas} reservas, {dato.cancelaciones} cancelaciones
              </title>
              <rect
                x={x}
                y={alturaUtil - alturaReservas}
                width={anchoBarra}
                height={alturaReservas}
                fill="#ffcc00"
                rx={0}
              />
              {dato.cancelaciones > 0 && (
                <rect
                  x={x}
                  y={alturaUtil - alturaReservas - alturaCancelaciones}
                  width={anchoBarra}
                  height={alturaCancelaciones}
                  fill="#2b313d"
                  rx={0}
                />
              )}
              {indice % paso === 0 && (
                <text
                  x={x + anchoBarra / 2}
                  y={ALTO - 8}
                  fontSize={9}
                  fill="#59606d"
                  textAnchor="middle"
                >
                  {dato.fecha.slice(5)}
                </text>
              )}
            </g>
          );
        })}
      </svg>

      <div className="fila pequeno silencio" style={{ gap: '1rem', marginTop: '0.4rem' }}>
        <span className="fila" style={{ gap: '0.35rem' }}>
          <span
            style={{ width: 11, height: 11, borderRadius: 3, background: '#ffcc00' }}
            aria-hidden
          />
          Reservas efectivas
        </span>
        <span className="fila" style={{ gap: '0.35rem' }}>
          <span
            style={{ width: 11, height: 11, borderRadius: 3, background: '#2b313d' }}
            aria-hidden
          />
          Cancelaciones
        </span>
      </div>
    </div>
  );
}
