import { useState, type FormEvent } from 'react';
import Modal from './Modal';
import type { Cancha, Deporte, FormularioCancha, Sesion } from '../tipos';
import { mensajeDeError } from '../utilidades';

const DURACIONES = [30, 60, 90, 120];

/**
 * Alta y edicion de una cancha.
 *
 * Solo se validan en el cliente las condiciones evidentes; la coherencia real
 * del horario la impone ms-canchas, y su mensaje de error se muestra tal cual
 * para que la regla viva en un unico lugar.
 */
export default function FormularioCanchaModal({
  sesion,
  deportes,
  cancha,
  alCerrar,
  alGuardar,
}: {
  sesion: Sesion;
  deportes: Deporte[];
  cancha: Cancha | null;
  alCerrar: () => void;
  alGuardar: () => void;
}) {
  const [datos, setDatos] = useState<FormularioCancha>({
    nombre: cancha?.nombre ?? '',
    deporteCodigo: cancha?.deporteCodigo ?? deportes[0]?.codigo ?? 'PADEL',
    horaApertura: cancha?.horaApertura ?? '07:00',
    horaCierre: cancha?.horaCierre ?? '22:00',
    duracionBloqueMinutos: cancha?.duracionBloqueMinutos ?? 60,
    ubicacion: cancha?.ubicacion ?? '',
  });
  const [error, setError] = useState<string | null>(null);
  const [detalles, setDetalles] = useState<string[]>([]);
  const [guardando, setGuardando] = useState(false);

  function actualizar<C extends keyof FormularioCancha>(campo: C, valor: FormularioCancha[C]) {
    setDatos((actual) => ({ ...actual, [campo]: valor }));
  }

  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    setError(null);
    setDetalles([]);
    setGuardando(true);
    const cuerpo = {
      nombre: datos.nombre.trim(),
      deporteCodigo: datos.deporteCodigo,
      horaApertura: datos.horaApertura,
      horaCierre: datos.horaCierre,
      duracionBloqueMinutos: datos.duracionBloqueMinutos,
      ubicacion: datos.ubicacion.trim() || null,
    };
    try {
      if (cancha) {
        await sesion.api.put(`/api/canchas/${cancha.id}`, cuerpo);
      } else {
        await sesion.api.post('/api/canchas', cuerpo);
      }
      alGuardar();
    } catch (fallo) {
      setError(mensajeDeError(fallo));
      const posiblesDetalles = (fallo as { detalles?: string[] }).detalles;
      setDetalles(posiblesDetalles ?? []);
    } finally {
      setGuardando(false);
    }
  }

  return (
    <Modal
      titulo={cancha ? `Editar ${cancha.nombre}` : 'Nueva cancha'}
      subtitulo="El horario de atencion define los bloques que se ofreceran en la grilla"
      alCerrar={alCerrar}
    >
      <form className="tarjeta-cuerpo pila" onSubmit={enviar} style={{ gap: '0.9rem' }}>
        <div className="campo">
          <label htmlFor="nombre">Nombre</label>
          <input
            id="nombre"
            value={datos.nombre}
            onChange={(e) => actualizar('nombre', e.target.value)}
            required
            maxLength={80}
            placeholder="Padel 4 - Central"
          />
        </div>

        <div className="campos-linea">
          <div className="campo">
            <label htmlFor="deporte">Deporte</label>
            <select
              id="deporte"
              value={datos.deporteCodigo}
              onChange={(e) => actualizar('deporteCodigo', e.target.value)}
            >
              {deportes.map((d) => (
                <option key={d.codigo} value={d.codigo}>
                  {d.nombre}
                </option>
              ))}
            </select>
          </div>

          <div className="campo">
            <label htmlFor="duracion">Bloque horario</label>
            <select
              id="duracion"
              value={datos.duracionBloqueMinutos}
              onChange={(e) => actualizar('duracionBloqueMinutos', Number(e.target.value))}
            >
              {DURACIONES.map((minutos) => (
                <option key={minutos} value={minutos}>
                  {minutos} minutos
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="campos-linea">
          <div className="campo">
            <label htmlFor="apertura">Hora de apertura</label>
            <input
              id="apertura"
              type="time"
              value={datos.horaApertura}
              onChange={(e) => actualizar('horaApertura', e.target.value)}
              required
            />
          </div>
          <div className="campo">
            <label htmlFor="cierre">Hora de cierre</label>
            <input
              id="cierre"
              type="time"
              value={datos.horaCierre}
              onChange={(e) => actualizar('horaCierre', e.target.value)}
              required
            />
          </div>
        </div>

        <div className="campo">
          <label htmlFor="ubicacion">Ubicacion (opcional)</label>
          <input
            id="ubicacion"
            value={datos.ubicacion}
            onChange={(e) => actualizar('ubicacion', e.target.value)}
            maxLength={120}
            placeholder="Bloque A - planta baja"
          />
        </div>

        {error && (
          <div className="aviso aviso-error">
            <div>{error}</div>
            {detalles.length > 0 && (
              <ul style={{ margin: '0.4rem 0 0', paddingLeft: '1.1rem' }}>
                {detalles.map((detalle) => (
                  <li key={detalle}>{detalle}</li>
                ))}
              </ul>
            )}
          </div>
        )}

        <div className="fila" style={{ justifyContent: 'flex-end' }}>
          <button type="button" className="btn" onClick={alCerrar}>
            Cancelar
          </button>
          <button type="submit" className="btn btn-primario" disabled={guardando}>
            {guardando && <span className="cargando" />} {cancha ? 'Guardar cambios' : 'Crear cancha'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
