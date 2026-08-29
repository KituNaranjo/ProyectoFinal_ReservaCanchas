import { useCallback, useEffect, useState, type FormEvent } from 'react';
import Modal from './Modal';
import type { Bloqueo, Cancha, Sesion } from '../tipos';
import { fechaCorta, hoyIso, mensajeDeError } from '../utilidades';

/**
 * Bloqueos de mantenimiento de una cancha.
 *
 * Un bloqueo no cancela las reservas ya confirmadas: marca los bloques como
 * BLOQUEADO en la grilla e impide reservarlos. Si hay reservas afectadas, el
 * administrador las cancela desde la pestana Reservas, que es la accion
 * prevista por la seccion 3.3.3 del alcance.
 */
export default function PanelBloqueos({
  sesion,
  cancha,
  alCerrar,
}: {
  sesion: Sesion;
  cancha: Cancha;
  alCerrar: () => void;
}) {
  const [bloqueos, setBloqueos] = useState<Bloqueo[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [fecha, setFecha] = useState(hoyIso());
  const [horaInicio, setHoraInicio] = useState('14:00');
  const [horaFin, setHoraFin] = useState('17:00');
  const [motivo, setMotivo] = useState('');
  const [guardando, setGuardando] = useState(false);

  const cargar = useCallback(async () => {
    setCargando(true);
    setError(null);
    try {
      setBloqueos(await sesion.api.get<Bloqueo[]>(`/api/canchas/${cancha.id}/bloqueos`));
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setCargando(false);
    }
  }, [sesion.api, cancha.id]);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  async function crear(evento: FormEvent) {
    evento.preventDefault();
    setError(null);
    setGuardando(true);
    try {
      await sesion.api.post(`/api/canchas/${cancha.id}/bloqueos`, {
        fecha,
        horaInicio,
        horaFin,
        motivo: motivo.trim(),
      });
      setMotivo('');
      await cargar();
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setGuardando(false);
    }
  }

  async function eliminar(bloqueo: Bloqueo) {
    if (!window.confirm('Eliminar este bloqueo de mantenimiento?')) return;
    setError(null);
    try {
      await sesion.api.delete(`/api/canchas/bloqueos/${bloqueo.id}`);
      await cargar();
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    }
  }

  return (
    <Modal
      titulo={`Mantenimiento · ${cancha.nombre}`}
      subtitulo="Bloqueos vigentes de hoy en adelante"
      ancho={620}
      alCerrar={alCerrar}
    >
      <div className="tarjeta-cuerpo pila">
        {error && <div className="aviso aviso-error">{error}</div>}

        <form className="pila" onSubmit={crear} style={{ gap: '0.7rem' }}>
          <div className="campos-linea">
            <div className="campo">
              <label htmlFor="fecha-bloqueo">Fecha</label>
              <input
                id="fecha-bloqueo"
                type="date"
                value={fecha}
                min={hoyIso()}
                onChange={(e) => setFecha(e.target.value)}
                required
              />
            </div>
            <div className="campo">
              <label htmlFor="inicio-bloqueo">Desde</label>
              <input
                id="inicio-bloqueo"
                type="time"
                value={horaInicio}
                onChange={(e) => setHoraInicio(e.target.value)}
                required
              />
            </div>
            <div className="campo">
              <label htmlFor="fin-bloqueo">Hasta</label>
              <input
                id="fin-bloqueo"
                type="time"
                value={horaFin}
                onChange={(e) => setHoraFin(e.target.value)}
                required
              />
            </div>
          </div>
          <div className="campo">
            <label htmlFor="motivo-bloqueo">Motivo</label>
            <input
              id="motivo-bloqueo"
              value={motivo}
              onChange={(e) => setMotivo(e.target.value)}
              required
              maxLength={200}
              placeholder="Reacondicionamiento de la superficie"
            />
          </div>
          <div className="fila" style={{ justifyContent: 'flex-end' }}>
            <button type="submit" className="btn btn-primario btn-sm" disabled={guardando}>
              {guardando && <span className="cargando" />} Registrar bloqueo
            </button>
          </div>
        </form>

        {cargando ? (
          <div className="vacio">
            <span className="cargando" />
          </div>
        ) : bloqueos.length === 0 ? (
          <div className="aviso aviso-neutro">Esta cancha no tiene bloqueos programados.</div>
        ) : (
          <div className="tabla-envoltura">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Fecha</th>
                  <th>Franja</th>
                  <th>Motivo</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {bloqueos.map((bloqueo) => (
                  <tr key={bloqueo.id}>
                    <td className="num">{fechaCorta(bloqueo.fecha)}</td>
                    <td className="num">
                      {bloqueo.horaInicio} - {bloqueo.horaFin}
                    </td>
                    <td className="pequeno">{bloqueo.motivo}</td>
                    <td style={{ textAlign: 'right' }}>
                      <button
                        type="button"
                        className="btn btn-sm btn-peligro"
                        onClick={() => void eliminar(bloqueo)}
                      >
                        Eliminar
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </Modal>
  );
}
