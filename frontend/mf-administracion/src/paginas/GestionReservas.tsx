import { useCallback, useEffect, useState } from 'react';
import type { Cancha, Reserva, Sesion } from '../tipos';
import { fechaCorta, mensajeDeError } from '../utilidades';

function haceDias(dias: number): string {
  const fecha = new Date();
  fecha.setDate(fecha.getDate() - dias);
  const desfase = fecha.getTimezoneOffset() * 60000;
  return new Date(fecha.getTime() - desfase).toISOString().slice(0, 10);
}

/**
 * Listado global de reservas con cancelacion administrativa (RN-03).
 *
 * El administrador puede cancelar cualquier reserva vigente, por ejemplo ante
 * un mantenimiento imprevisto de la cancha.
 */
export default function GestionReservas({ sesion }: { sesion: Sesion }) {
  const [reservas, setReservas] = useState<Reserva[]>([]);
  const [canchas, setCanchas] = useState<Cancha[]>([]);
  const [desde, setDesde] = useState(haceDias(15));
  const [hasta, setHasta] = useState(haceDias(-30));
  const [canchaId, setCanchaId] = useState<string>('');
  const [estado, setEstado] = useState<string>('');
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [cancelando, setCancelando] = useState<number | null>(null);

  useEffect(() => {
    sesion.api
      .get<Cancha[]>('/api/canchas')
      .then(setCanchas)
      .catch((fallo) => setError(mensajeDeError(fallo)));
  }, [sesion.api]);

  const cargar = useCallback(async () => {
    setCargando(true);
    setError(null);
    try {
      setReservas(
        await sesion.api.get<Reserva[]>('/api/reservas', {
          desde,
          hasta,
          canchaId: canchaId || undefined,
          estado: estado || undefined,
        }),
      );
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setCargando(false);
    }
  }, [sesion.api, desde, hasta, canchaId, estado]);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  async function cancelar(reserva: Reserva) {
    const motivo = window.prompt(
      `Cancelar la reserva de ${reserva.usuarioEmail} en ${reserva.canchaNombre} ` +
        `(${fechaCorta(reserva.fecha)} ${reserva.horaInicio})?\n\nMotivo:`,
      'Mantenimiento imprevisto de la cancha',
    );
    if (motivo === null) return;

    setCancelando(reserva.id);
    setError(null);
    setAviso(null);
    try {
      await sesion.api.post(`/api/reservas/${reserva.id}/cancelar`, { motivo: motivo.trim() });
      setAviso(`Se cancelo la reserva #${reserva.id} y el bloque horario quedo liberado.`);
      await cargar();
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setCancelando(null);
    }
  }

  return (
    <div className="pila">
      {error && <div className="aviso aviso-error">{error}</div>}
      {aviso && <div className="aviso aviso-exito">{aviso}</div>}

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
            <div className="campo">
              <label htmlFor="cancha">Cancha</label>
              <select id="cancha" value={canchaId} onChange={(e) => setCanchaId(e.target.value)}>
                <option value="">Todas</option>
                {canchas.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombre}
                  </option>
                ))}
              </select>
            </div>
            <div className="campo">
              <label htmlFor="estado">Estado</label>
              <select id="estado" value={estado} onChange={(e) => setEstado(e.target.value)}>
                <option value="">Todos</option>
                <option value="CONFIRMADA">Confirmada</option>
                <option value="CANCELADA">Cancelada</option>
                <option value="FINALIZADA">Finalizada</option>
              </select>
            </div>
          </div>
        </div>
      </div>

      <div className="tarjeta">
        <div className="tarjeta-cabecera">
          <div>
            <h2 className="tarjeta-titulo">Reservas del sistema</h2>
            <p className="tarjeta-sub">
              {reservas.length} resultado{reservas.length === 1 ? '' : 's'} en el periodo seleccionado
            </p>
          </div>
          <button type="button" className="btn btn-sm" onClick={() => void cargar()}>
            Actualizar
          </button>
        </div>

        {cargando ? (
          <div className="vacio">
            <span className="cargando" />
          </div>
        ) : reservas.length === 0 ? (
          <div className="vacio">No hay reservas que coincidan con los filtros.</div>
        ) : (
          <div className="tabla-envoltura">
            <table className="tabla">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Usuario</th>
                  <th>Cancha</th>
                  <th>Fecha</th>
                  <th>Horario</th>
                  <th>Estado</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {reservas.map((reserva) => (
                  <tr key={reserva.id}>
                    <td className="num silencio">{reserva.id}</td>
                    <td className="pequeno">{reserva.usuarioEmail}</td>
                    <td>{reserva.canchaNombre}</td>
                    <td className="num">{fechaCorta(reserva.fecha)}</td>
                    <td className="num">
                      {reserva.horaInicio} - {reserva.horaFin}
                    </td>
                    <td>
                      {reserva.estado === 'CONFIRMADA' && (
                        <span className="insignia insignia-exito">Confirmada</span>
                      )}
                      {reserva.estado === 'FINALIZADA' && (
                        <span className="insignia insignia-neutra">Finalizada</span>
                      )}
                      {reserva.estado === 'CANCELADA' && (
                        <span
                          className="insignia insignia-peligro"
                          title={
                            reserva.motivoCancelacion
                              ? `${reserva.motivoCancelacion} (${reserva.canceladaPor ?? ''})`
                              : undefined
                          }
                        >
                          Cancelada
                        </span>
                      )}
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      {reserva.cancelable && (
                        <button
                          type="button"
                          className="btn btn-sm btn-peligro"
                          disabled={cancelando === reserva.id}
                          onClick={() => void cancelar(reserva)}
                        >
                          {cancelando === reserva.id ? <span className="cargando" /> : null} Cancelar
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
