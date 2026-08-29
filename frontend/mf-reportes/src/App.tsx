import { useCallback, useEffect, useState } from 'react';
import { BarrasHorizontales, ColumnasPorDia } from './componentes/Graficos';
import type { OcupacionCancha, Sesion, Tablero } from './tipos';
import { fechaCorta, mensajeDeError } from './utilidades';
import './estilos.css';

function desplazar(dias: number): string {
  const fecha = new Date();
  fecha.setDate(fecha.getDate() + dias);
  const desfase = fecha.getTimezoneOffset() * 60000;
  return new Date(fecha.getTime() - desfase).toISOString().slice(0, 10);
}

/**
 * Tablero de reportes basicos (seccion 3.3.5), expuesto via Module Federation.
 *
 * Se consume un unico endpoint agregado de ms-reportes: el calculo vive en el
 * backend y el microfrontend se limita a presentarlo.
 */
export default function App({ sesion }: { sesion: Sesion }) {
  // Por defecto se reportan los ultimos 30 dias: incluir fechas futuras
  // inflaria las horas ofertadas y hundiria el porcentaje de ocupacion.
  const [desde, setDesde] = useState(desplazar(-30));
  const [hasta, setHasta] = useState(desplazar(0));
  const [tablero, setTablero] = useState<Tablero | null>(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    setCargando(true);
    setError(null);
    try {
      setTablero(await sesion.api.get<Tablero>('/api/reportes/tablero', { desde, hasta }));
    } catch (fallo) {
      setTablero(null);
      setError(mensajeDeError(fallo));
    } finally {
      setCargando(false);
    }
  }, [sesion.api, desde, hasta]);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  if (!sesion.esAdministrador) {
    return <div className="aviso aviso-error">Este modulo esta reservado al rol Administrador.</div>;
  }

  return (
    <div className="pila">
      <div className="fila-entre">
        <div>
          <h1>Reportes</h1>
          <p className="silencio pequeno" style={{ margin: 0 }}>
            Ocupacion, reservas por periodo, cancelaciones y demanda por cancha.
          </p>
        </div>
        <span className="sello-mf" title="Microfrontend remoto cargado via Module Federation">mf-reportes</span>
      </div>

      <div className="tarjeta">
        <div className="tarjeta-cuerpo">
          <div className="campos-linea">
            <div className="campo">
              <label htmlFor="desde">Desde</label>
              <input id="desde" type="date" value={desde} onChange={(e) => setDesde(e.target.value)} />
            </div>
            <div className="campo">
              <label htmlFor="hasta">Hasta</label>
              <input id="hasta" type="date" value={hasta} onChange={(e) => setHasta(e.target.value)} />
            </div>
            <button type="button" className="btn" onClick={() => void cargar()} disabled={cargando}>
              {cargando ? <span className="cargando" /> : null} Actualizar
            </button>
            <div className="fila" style={{ gap: '0.4rem' }}>
              <button
                type="button"
                className="btn btn-sm"
                onClick={() => {
                  setDesde(desplazar(-7));
                  setHasta(desplazar(0));
                }}
              >
                Ultimos 7 dias
              </button>
              <button
                type="button"
                className="btn btn-sm"
                onClick={() => {
                  setDesde(desplazar(-30));
                  setHasta(desplazar(0));
                }}
              >
                Ultimos 30 dias
              </button>
            </div>
          </div>
        </div>
      </div>

      {error && <div className="aviso aviso-error">{error}</div>}

      {cargando && !tablero ? (
        <div className="vacio">
          <span className="cargando" />
        </div>
      ) : tablero ? (
        <Contenido tablero={tablero} />
      ) : null}
    </div>
  );
}

function Contenido({ tablero }: { tablero: Tablero }) {
  const { ocupacion, reservasPorPeriodo, cancelaciones, demanda } = tablero;

  return (
    <div className="pila">
      <div className="rejilla">
        <Indicador
          etiqueta="Reservas efectivas"
          valor={reservasPorPeriodo.totalReservas}
          nota={`${ocupacion.diasDelPeriodo} dias · ${fechaCorta(tablero.desde)} a ${fechaCorta(tablero.hasta)}`}
        />
        <Indicador
          etiqueta="Horas reservadas"
          valor={ocupacion.horasReservadasTotales}
          nota={`sobre ${ocupacion.horasDisponiblesTotales} horas ofertadas`}
        />
        <Indicador
          etiqueta="Ocupacion global"
          valor={`${ocupacion.porcentajeOcupacionGlobal}%`}
          nota="Horas reservadas / horas disponibles"
        />
        <Indicador
          etiqueta="Cancelaciones"
          valor={cancelaciones.totalCancelaciones}
          nota={`Tasa de cancelacion ${cancelaciones.tasaCancelacion}%`}
        />
      </div>

      <div className="tarjeta">
        <div className="tarjeta-cabecera">
          <div>
            <h2 className="tarjeta-titulo">Porcentaje de ocupacion por cancha</h2>
            <p className="tarjeta-sub">
              Horas reservadas sobre las horas ofertadas en el horario de atencion
            </p>
          </div>
        </div>
        <div className="tarjeta-cuerpo">
          <BarrasHorizontales
            maximo={100}
            datos={ocupacion.canchas
              .filter((c) => c.activa)
              .map((c) => ({
                etiqueta: c.canchaNombre,
                valor: c.porcentajeOcupacion,
                sufijo: '%',
              }))}
          />
        </div>
      </div>

      <div className="tarjeta">
        <div className="tarjeta-cabecera">
          <div>
            <h2 className="tarjeta-titulo">Reservas por periodo</h2>
            <p className="tarjeta-sub">Volumen diario de reservas efectivas y cancelaciones</p>
          </div>
        </div>
        <div className="tarjeta-cuerpo">
          <ColumnasPorDia datos={reservasPorPeriodo.porDia} />
        </div>
      </div>

      <div className="rejilla" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))' }}>
        <div className="tarjeta">
          <div className="tarjeta-cabecera">
            <h2 className="tarjeta-titulo">Reservas por deporte</h2>
          </div>
          <div className="tarjeta-cuerpo">
            <BarrasHorizontales
              datos={reservasPorPeriodo.porDeporte.map((d) => ({
                etiqueta: d.etiqueta,
                valor: d.reservas,
              }))}
            />
          </div>
        </div>

        <div className="tarjeta">
          <div className="tarjeta-cabecera">
            <h2 className="tarjeta-titulo">Cancelaciones por cancha</h2>
          </div>
          <div className="tarjeta-cuerpo">
            <BarrasHorizontales
              alterna
              datos={cancelaciones.porCancha.map((c) => ({
                etiqueta: c.canchaNombre,
                valor: c.cancelaciones,
              }))}
            />
          </div>
        </div>
      </div>

      <div className="rejilla" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))' }}>
        <RankingDemanda titulo="Canchas con mayor demanda" canchas={demanda.mayorDemanda} />
        <RankingDemanda titulo="Canchas con menor demanda" canchas={demanda.menorDemanda} />
      </div>

      <div className="tarjeta">
        <div className="tarjeta-cabecera">
          <h2 className="tarjeta-titulo">Detalle por cancha</h2>
        </div>
        <div className="tabla-envoltura">
          <table className="tabla">
            <thead>
              <tr>
                <th>Cancha</th>
                <th>Deporte</th>
                <th style={{ textAlign: 'right' }}>Reservas</th>
                <th style={{ textAlign: 'right' }}>Horas reservadas</th>
                <th style={{ textAlign: 'right' }}>Horas ofertadas</th>
                <th style={{ textAlign: 'right' }}>Ocupacion</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              {ocupacion.canchas.map((cancha) => (
                <tr key={cancha.canchaId}>
                  <td style={{ fontWeight: 550 }}>{cancha.canchaNombre}</td>
                  <td className="silencio">{cancha.deporteCodigo}</td>
                  <td className="num" style={{ textAlign: 'right' }}>
                    {cancha.reservas}
                  </td>
                  <td className="num" style={{ textAlign: 'right' }}>
                    {cancha.horasReservadas}
                  </td>
                  <td className="num" style={{ textAlign: 'right' }}>
                    {cancha.horasDisponibles}
                  </td>
                  <td className="num" style={{ textAlign: 'right', fontWeight: 600 }}>
                    {cancha.porcentajeOcupacion}%
                  </td>
                  <td>
                    <span
                      className={`insignia ${cancha.activa ? 'insignia-exito' : 'insignia-neutra'}`}
                    >
                      {cancha.activa ? 'Activa' : 'Inactiva'}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

function Indicador({
  etiqueta,
  valor,
  nota,
}: {
  etiqueta: string;
  valor: string | number;
  nota: string;
}) {
  return (
    <div className="kpi">
      <div className="kpi-etiqueta">{etiqueta}</div>
      <div className="kpi-valor">{valor}</div>
      <div className="kpi-nota">{nota}</div>
    </div>
  );
}

function RankingDemanda({ titulo, canchas }: { titulo: string; canchas: OcupacionCancha[] }) {
  return (
    <div className="tarjeta">
      <div className="tarjeta-cabecera">
        <h2 className="tarjeta-titulo">{titulo}</h2>
      </div>
      <div className="tarjeta-cuerpo">
        {canchas.length === 0 ? (
          <div className="vacio">Sin datos en el periodo.</div>
        ) : (
          <ol style={{ margin: 0, paddingLeft: '1.2rem' }}>
            {canchas.map((cancha) => (
              <li key={cancha.canchaId} style={{ marginBottom: '0.45rem' }}>
                <div className="fila-entre" style={{ gap: '0.5rem' }}>
                  <span>{cancha.canchaNombre}</span>
                  <span className="pequeno silencio num">
                    {cancha.reservas} reservas · {cancha.porcentajeOcupacion}%
                  </span>
                </div>
              </li>
            ))}
          </ol>
        )}
      </div>
    </div>
  );
}
