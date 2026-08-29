import { useCallback, useEffect, useMemo, useState } from 'react';
import LaminaCancha from '../componentes/LaminaCancha';
import type { BloqueHorario, Cancha, Disponibilidad as GrillaDisponibilidad, Sesion } from '../tipos';
import { fechaLarga, hoyIso, mensajeDeError } from '../utilidades';

interface Props {
  sesion: Sesion;
  puedeReservar: boolean;
  alReservar: () => void;
}

/** Ventana de anticipacion que aplica el backend (app.reservas.dias-anticipacion-maxima). */
const DIAS_ANTICIPACION = 30;

function sumarDias(dias: number): string {
  const fecha = new Date();
  fecha.setDate(fecha.getDate() + dias);
  const mes = String(fecha.getMonth() + 1).padStart(2, '0');
  const dia = String(fecha.getDate()).padStart(2, '0');
  return `${fecha.getFullYear()}-${mes}-${dia}`;
}

/**
 * Consulta de disponibilidad (seccion 3.3.1) y creacion de reserva (3.3.2).
 *
 * <p>El recorrido va de lo general a lo concreto: se acota la busqueda por
 * deporte y fecha, se elige una cancha entre las que quedan, y por ultimo se
 * toma un bloque horario. Elegir el bloque no reserva de inmediato: aparece
 * una barra que pide confirmacion explicita.</p>
 *
 * <p>El estado de cada bloque lo calcula el backend; el frontend solo lo
 * pinta, de modo que las reglas de negocio no quedan duplicadas.</p>
 */
export default function Disponibilidad({ sesion, puedeReservar, alReservar }: Props) {
  const [canchas, setCanchas] = useState<Cancha[]>([]);
  const [deporte, setDeporte] = useState<string>('TODOS');
  const [canchaId, setCanchaId] = useState<number | null>(null);
  const [fecha, setFecha] = useState<string>(hoyIso());
  const [grilla, setGrilla] = useState<GrillaDisponibilidad | null>(null);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);
  const [elegido, setElegido] = useState<BloqueHorario | null>(null);
  const [reservando, setReservando] = useState(false);

  // ------------------------------------------------------------- catalogo
  useEffect(() => {
    let vigente = true;
    sesion.api
      .get<Cancha[]>('/api/canchas', { activa: true })
      .then((datos) => {
        if (!vigente) return;
        setCanchas(datos);
        setCanchaId((actual) => actual ?? datos[0]?.id ?? null);
      })
      .catch((fallo) => vigente && setError(mensajeDeError(fallo)));
    return () => {
      vigente = false;
    };
  }, [sesion.api]);

  const deportes = useMemo(() => {
    const mapa = new Map<string, string>();
    canchas.forEach((c) => mapa.set(c.deporteCodigo, c.deporteNombre));
    return Array.from(mapa, ([codigo, nombre]) => ({ codigo, nombre }));
  }, [canchas]);

  const canchasFiltradas = useMemo(
    () => (deporte === 'TODOS' ? canchas : canchas.filter((c) => c.deporteCodigo === deporte)),
    [canchas, deporte],
  );

  // Si el filtro deja fuera la cancha elegida, se pasa a la primera del grupo
  // para no dejar la grilla apuntando a algo que ya no se muestra.
  useEffect(() => {
    if (canchasFiltradas.length === 0) {
      setCanchaId(null);
    } else if (!canchasFiltradas.some((c) => c.id === canchaId)) {
      setCanchaId(canchasFiltradas[0].id);
    }
  }, [canchasFiltradas, canchaId]);

  // -------------------------------------------------------- disponibilidad
  const consultar = useCallback(async () => {
    if (!canchaId) {
      setGrilla(null);
      return;
    }
    setCargando(true);
    setError(null);
    try {
      setGrilla(
        await sesion.api.get<GrillaDisponibilidad>('/api/disponibilidad', { canchaId, fecha }),
      );
    } catch (fallo) {
      setGrilla(null);
      setError(mensajeDeError(fallo));
    } finally {
      setCargando(false);
    }
  }, [sesion.api, canchaId, fecha]);

  useEffect(() => {
    void consultar();
  }, [consultar]);

  useEffect(() => {
    setElegido(null);
    setExito(null);
  }, [canchaId, fecha]);

  // ---------------------------------------------------------------- reservar
  async function confirmar() {
    if (!canchaId || !grilla || !elegido) return;
    setReservando(true);
    setError(null);
    setExito(null);
    try {
      await sesion.api.post('/api/reservas', { canchaId, fecha, horaInicio: elegido.horaInicio });
      setExito(
        `Reserva confirmada · ${grilla.canchaNombre} · ${fechaLarga(fecha)} · ${elegido.horaInicio} a ${elegido.horaFin}`,
      );
      setElegido(null);
      alReservar();
      await consultar();
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setReservando(false);
    }
  }

  const cancha = canchas.find((c) => c.id === canchaId);
  const libres = grilla?.bloquesDisponibles ?? 0;

  return (
    <div className="pila">
      {/* --------------------------------- hero --------------------------------- */}
      <section className="hero">
        <div className="hero-contenido">
          <span className="hero-rotulo">Padel · Tenis · Basquet</span>
          <h1>Encuentre y reserve su cancha</h1>

          <div className="buscador">
            <div className="buscador-campo">
              <label htmlFor="b-deporte">Deporte</label>
              <select id="b-deporte" value={deporte} onChange={(e) => setDeporte(e.target.value)}>
                <option value="TODOS">Todos los deportes</option>
                {deportes.map((d) => (
                  <option key={d.codigo} value={d.codigo}>
                    {d.nombre}
                  </option>
                ))}
              </select>
            </div>

            <div className="buscador-campo">
              <label htmlFor="b-cancha">Cancha</label>
              <select
                id="b-cancha"
                value={canchaId ?? ''}
                onChange={(e) => setCanchaId(Number(e.target.value))}
                disabled={canchasFiltradas.length === 0}
              >
                {canchasFiltradas.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombre}
                  </option>
                ))}
              </select>
            </div>

            <div className="buscador-campo">
              <label htmlFor="b-fecha">Fecha</label>
              <input
                id="b-fecha"
                type="date"
                value={fecha}
                min={hoyIso()}
                max={sumarDias(DIAS_ANTICIPACION)}
                onChange={(e) => setFecha(e.target.value)}
              />
            </div>

            <button type="button" className="buscador-btn" onClick={() => void consultar()}>
              {cargando ? 'Buscando' : 'Buscar horarios'}
            </button>
          </div>
        </div>
      </section>

      {error && <div className="aviso aviso-error">{error}</div>}
      {exito && <div className="aviso aviso-exito">{exito}</div>}

      {!puedeReservar && (
        <div className="aviso aviso-info">
          Su rol es Administrador: puede consultar la disponibilidad, pero la creacion de reservas
          esta reservada al usuario final.
        </div>
      )}

      {/* ------------------------------- canchas ------------------------------- */}
      <section>
        <div className="titulo-seccion">
          <h2>Canchas del complejo</h2>
          <span>
            {canchasFiltradas.length} {canchasFiltradas.length === 1 ? 'cancha' : 'canchas'}
            {deporte !== 'TODOS' ? ' en este deporte' : ' en total'}
          </span>
        </div>

        {canchasFiltradas.length === 0 ? (
          <div className="tarjeta">
            <div className="vacio">No hay canchas activas para el deporte seleccionado.</div>
          </div>
        ) : (
          <div className="rejilla-canchas">
            {canchasFiltradas.map((c) => (
              <button
                key={c.id}
                type="button"
                className={`tarjeta-cancha ${c.id === canchaId ? 'tarjeta-cancha-activa' : ''}`}
                onClick={() => setCanchaId(c.id)}
                aria-pressed={c.id === canchaId}
              >
                <div className="cancha-lamina">
                  <LaminaCancha deporte={c.deporteCodigo} nombre={c.nombre} />
                  <span className="cancha-chip">{c.deporteNombre}</span>
                  {c.id === canchaId && grilla && (
                    <span className="cancha-libres">{libres} libres</span>
                  )}
                </div>

                <div className="cancha-cuerpo">
                  <div className="cancha-nombre">{c.nombre}</div>
                  <div className="cancha-deporte">{c.ubicacion ?? 'Complejo deportivo'}</div>
                  <div className="cancha-linea">
                    <Reloj />
                    {c.horaApertura} – {c.horaCierre}
                  </div>
                </div>

                <div className="cancha-pie">
                  <div className="cancha-dato">
                    {c.duracionBloqueMinutos} min
                    <small>Por bloque</small>
                  </div>
                  <span className={`btn btn-sm ${c.id === canchaId ? 'btn-primario' : ''}`}>
                    {c.id === canchaId ? 'Seleccionada' : 'Elegir'}
                  </span>
                </div>
              </button>
            ))}
          </div>
        )}
      </section>

      {/* ----------------------------- disponibilidad ---------------------------- */}
      <section>
        <div className="titulo-seccion">
          <h2>Disponibilidad</h2>
          <span>
            {cancha ? cancha.nombre : 'Sin cancha'} · {fechaLarga(fecha)}
          </span>
        </div>

        <div className="tarjeta">
          <div className="tarjeta-cuerpo">
            {cargando && !grilla ? (
              <div className="vacio">
                <span className="cargando" />
              </div>
            ) : !grilla || grilla.bloques.length === 0 ? (
              <div className="vacio">No hay bloques horarios configurados para esta cancha.</div>
            ) : (
              <>
                <div className="rejilla-horas">
                  {grilla.bloques.map((bloque) => (
                    <ChipHora
                      key={bloque.horaInicio}
                      bloque={bloque}
                      reservable={puedeReservar && bloque.estado === 'DISPONIBLE'}
                      elegido={elegido?.horaInicio === bloque.horaInicio}
                      onElegir={() => setElegido(bloque)}
                    />
                  ))}
                </div>

                <div className="leyenda" style={{ marginTop: '1rem' }}>
                  <span>
                    <i style={{ background: '#fff', border: '2px solid var(--tinta)' }} /> Libre
                  </span>
                  <span>
                    <i style={{ background: 'var(--tinta)' }} /> Ocupado
                  </span>
                  <span>
                    <i
                      style={{
                        background: 'repeating-linear-gradient(45deg,#14161b 0 4px,#2b313d 4px 8px)',
                      }}
                    />{' '}
                    Mantenimiento
                  </span>
                  <span>
                    <i style={{ background: 'var(--superficie-2)', border: '1px solid var(--linea)' }} />{' '}
                    Transcurrido
                  </span>
                </div>

                {elegido && (
                  <div className="barra-confirmar">
                    <div>
                      <span className="rotulo">Va a reservar</span>
                      <strong>
                        {cancha?.nombre} · {elegido.horaInicio} – {elegido.horaFin}
                      </strong>
                    </div>
                    <div className="fila" style={{ gap: '0.5rem' }}>
                      <button
                        type="button"
                        className="btn btn-sm"
                        style={{ background: 'transparent', color: '#fff', borderColor: 'var(--tinta-3)' }}
                        onClick={() => setElegido(null)}
                        disabled={reservando}
                      >
                        Cancelar
                      </button>
                      <button
                        type="button"
                        className="btn btn-primario"
                        onClick={() => void confirmar()}
                        disabled={reservando}
                      >
                        {reservando && <span className="cargando cargando-claro" />}
                        {reservando ? 'Reservando' : 'Confirmar reserva'}
                      </button>
                    </div>
                  </div>
                )}
              </>
            )}
          </div>
        </div>
      </section>
    </div>
  );
}

/**
 * Un bloque horario de la rejilla.
 *
 * <p>Los bloques no reservables no se ocultan: verlos con su motivo explica
 * por que el dia esta como esta, que es justamente lo que el usuario quiere
 * saber al consultar la disponibilidad.</p>
 */
function ChipHora({
  bloque,
  reservable,
  elegido,
  onElegir,
}: {
  bloque: BloqueHorario;
  reservable: boolean;
  elegido: boolean;
  onElegir: () => void;
}) {
  const clase = bloque.esMia
    ? 'hora-mia'
    : bloque.estado === 'OCUPADO'
      ? 'hora-ocupada'
      : bloque.estado === 'BLOQUEADO'
        ? 'hora-bloqueada'
        : bloque.estado === 'NO_DISPONIBLE'
          ? 'hora-pasada'
          : elegido
            ? 'hora-elegida'
            : 'hora-libre';

  const nota = bloque.esMia
    ? 'Suya'
    : bloque.estado === 'OCUPADO'
      ? 'Ocupado'
      : bloque.estado === 'BLOQUEADO'
        ? 'Mantenim.'
        : bloque.estado === 'NO_DISPONIBLE'
          ? 'Pasado'
          : reservable
            ? elegido
              ? 'Elegido'
              : 'Libre'
            : 'Libre';

  return (
    <button
      type="button"
      className={`hora-chip ${clase}`}
      disabled={!reservable}
      onClick={onElegir}
      title={bloque.detalle ?? undefined}
    >
      {bloque.horaInicio}
      <small>{nota}</small>
    </button>
  );
}

function Reloj() {
  return (
    <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" aria-hidden>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 7v5l3 2" strokeLinecap="round" />
    </svg>
  );
}
