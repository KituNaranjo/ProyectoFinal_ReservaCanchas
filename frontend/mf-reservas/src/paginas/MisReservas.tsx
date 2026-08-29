import { useCallback, useEffect, useState } from 'react';
import type { Reserva, Sesion } from '../tipos';
import { fechaCorta, mensajeDeError } from '../utilidades';

/**
 * Historial de reservas del usuario (seccion 3.2, pantalla "Mis reservas").
 *
 * La accion de cancelar se muestra solo cuando el backend marca la reserva
 * como cancelable, es decir cuando se cumplen RN-03 y RN-04.
 */
export default function MisReservas({ sesion, recarga }: { sesion: Sesion; recarga: number }) {
  const [reservas, setReservas] = useState<Reserva[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [cancelando, setCancelando] = useState<number | null>(null);

  const cargar = useCallback(async () => {
    setCargando(true);
    setError(null);
    try {
      setReservas(await sesion.api.get<Reserva[]>('/api/reservas/mias'));
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setCargando(false);
    }
  }, [sesion.api]);

  useEffect(() => {
    void cargar();
  }, [cargar, recarga]);

  async function cancelar(reserva: Reserva) {
    const confirmado = window.confirm(
      `Cancelar la reserva de ${reserva.canchaNombre} del ${fechaCorta(reserva.fecha)} ` +
        `a las ${reserva.horaInicio}?\n\nEl bloque quedara disponible para otros usuarios.`,
    );
    if (!confirmado) return;

    setCancelando(reserva.id);
    setError(null);
    setAviso(null);
    try {
      await sesion.api.post(`/api/reservas/${reserva.id}/cancelar`, {});
      setAviso('La reserva fue cancelada y el bloque horario quedo liberado.');
      await cargar();
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setCancelando(null);
    }
  }

  const activas = reservas.filter((r) => r.estado === 'CONFIRMADA').length;

  return (
    <div className="pila">
      {error && <div className="aviso aviso-error">{error}</div>}
      {aviso && <div className="aviso aviso-exito">{aviso}</div>}

      <div className="tarjeta">
        <div className="tarjeta-cabecera">
          <div>
            <h2 className="tarjeta-titulo">Mis reservas</h2>
            <p className="tarjeta-sub">
              {reservas.length} registro{reservas.length === 1 ? '' : 's'} en total ·{' '}
              {activas} confirmada{activas === 1 ? '' : 's'}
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
          <div className="vacio">
            Todavia no tiene reservas registradas. Use la pestana &laquo;Consultar
            disponibilidad&raquo; para crear la primera.
          </div>
        ) : (
          <div className="tabla-envoltura">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Cancha</th>
                  <th>Deporte</th>
                  <th>Fecha</th>
                  <th>Horario</th>
                  <th>Estado</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {reservas.map((reserva) => (
                  <tr key={reserva.id}>
                    <td>{reserva.canchaNombre}</td>
                    <td className="silencio">{reserva.deporteCodigo}</td>
                    <td className="num">{fechaCorta(reserva.fecha)}</td>
                    <td className="num">
                      {reserva.horaInicio} - {reserva.horaFin}
                    </td>
                    <td>
                      <EstadoReserva reserva={reserva} />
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

export function EstadoReserva({ reserva }: { reserva: Reserva }) {
  if (reserva.estado === 'CONFIRMADA') {
    return <span className="insignia insignia-exito">Confirmada</span>;
  }
  if (reserva.estado === 'FINALIZADA') {
    return <span className="insignia insignia-neutra">Finalizada</span>;
  }
  return (
    <span className="insignia insignia-peligro" title={reserva.motivoCancelacion ?? undefined}>
      Cancelada
    </span>
  );
}
