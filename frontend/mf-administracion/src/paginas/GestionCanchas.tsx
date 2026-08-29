import { useCallback, useEffect, useState } from 'react';
import FormularioCanchaModal from './FormularioCanchaModal';
import PanelBloqueos from './PanelBloqueos';
import type { Cancha, Deporte, Sesion } from '../tipos';
import { mensajeDeError } from '../utilidades';

/**
 * ABM del catalogo de canchas (seccion 3.3.4, RN-07).
 *
 * Las canchas no se eliminan nunca: se inactivan, para que las reservas
 * historicas que las referencian sigan teniendo sentido en los reportes.
 */
export default function GestionCanchas({ sesion }: { sesion: Sesion }) {
  const [canchas, setCanchas] = useState<Cancha[]>([]);
  const [deportes, setDeportes] = useState<Deporte[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [editando, setEditando] = useState<Cancha | null>(null);
  const [creando, setCreando] = useState(false);
  const [bloqueosDe, setBloqueosDe] = useState<Cancha | null>(null);

  const cargar = useCallback(async () => {
    setCargando(true);
    setError(null);
    try {
      const [listaCanchas, listaDeportes] = await Promise.all([
        sesion.api.get<Cancha[]>('/api/canchas'),
        sesion.api.get<Deporte[]>('/api/deportes'),
      ]);
      setCanchas(listaCanchas);
      setDeportes(listaDeportes);
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setCargando(false);
    }
  }, [sesion.api]);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  async function cambiarEstado(cancha: Cancha) {
    const activar = !cancha.activa;
    if (
      !activar &&
      !window.confirm(
        `Inactivar ${cancha.nombre}?\n\nDejara de admitir nuevas reservas, pero se conservara su historico.`,
      )
    ) {
      return;
    }
    setError(null);
    setAviso(null);
    try {
      await sesion.api.patch(`/api/canchas/${cancha.id}/estado`, { activa: activar });
      setAviso(`La cancha ${cancha.nombre} fue ${activar ? 'activada' : 'inactivada'}.`);
      await cargar();
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    }
  }

  async function alGuardar() {
    setCreando(false);
    setEditando(null);
    setAviso('El catalogo de canchas se actualizo correctamente.');
    await cargar();
  }

  return (
    <div className="pila">
      {error && <div className="aviso aviso-error">{error}</div>}
      {aviso && <div className="aviso aviso-exito">{aviso}</div>}

      <div className="tarjeta">
        <div className="tarjeta-cabecera">
          <div>
            <h2 className="tarjeta-titulo">Catalogo de canchas</h2>
            <p className="tarjeta-sub">
              {canchas.filter((c) => c.activa).length} activas de {canchas.length} registradas
            </p>
          </div>
          <button type="button" className="btn btn-primario btn-sm" onClick={() => setCreando(true)}>
            Nueva cancha
          </button>
        </div>

        {cargando ? (
          <div className="vacio">
            <span className="cargando" />
          </div>
        ) : canchas.length === 0 ? (
          <div className="vacio">No hay canchas registradas.</div>
        ) : (
          <div className="tabla-envoltura">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Cancha</th>
                  <th>Deporte</th>
                  <th>Horario</th>
                  <th>Bloque</th>
                  <th>Ubicacion</th>
                  <th>Estado</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {canchas.map((cancha) => (
                  <tr key={cancha.id}>
                    <td style={{ fontWeight: 550 }}>{cancha.nombre}</td>
                    <td>
                      <span className="insignia insignia-marca">{cancha.deporteNombre}</span>
                    </td>
                    <td className="num">
                      {cancha.horaApertura} - {cancha.horaCierre}
                    </td>
                    <td className="num">{cancha.duracionBloqueMinutos} min</td>
                    <td className="silencio pequeno">{cancha.ubicacion ?? '-'}</td>
                    <td>
                      <span
                        className={`insignia ${cancha.activa ? 'insignia-exito' : 'insignia-neutra'}`}
                      >
                        {cancha.activa ? 'Activa' : 'Inactiva'}
                      </span>
                    </td>
                    <td style={{ textAlign: 'right', whiteSpace: 'nowrap' }}>
                      <button
                        type="button"
                        className="btn btn-sm"
                        onClick={() => setBloqueosDe(cancha)}
                        style={{ marginRight: 6 }}
                      >
                        Mantenimiento
                      </button>
                      <button
                        type="button"
                        className="btn btn-sm"
                        onClick={() => setEditando(cancha)}
                        style={{ marginRight: 6 }}
                      >
                        Editar
                      </button>
                      <button
                        type="button"
                        className={`btn btn-sm ${cancha.activa ? 'btn-peligro' : ''}`}
                        onClick={() => void cambiarEstado(cancha)}
                      >
                        {cancha.activa ? 'Inactivar' : 'Activar'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {(creando || editando) && (
        <FormularioCanchaModal
          sesion={sesion}
          deportes={deportes}
          cancha={editando}
          alCerrar={() => {
            setCreando(false);
            setEditando(null);
          }}
          alGuardar={() => void alGuardar()}
        />
      )}

      {bloqueosDe && (
        <PanelBloqueos sesion={sesion} cancha={bloqueosDe} alCerrar={() => setBloqueosDe(null)} />
      )}
    </div>
  );
}
