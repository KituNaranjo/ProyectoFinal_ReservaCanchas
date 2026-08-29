import { useCallback, useEffect, useState } from 'react';
import type { Sesion, Usuario } from '../tipos';
import { mensajeDeError } from '../utilidades';

/**
 * Padron de usuarios: activacion e inactivacion.
 *
 * Un usuario inactivo no puede iniciar sesion, por lo que tampoco puede
 * reservar. No se ofrece eliminar: romperia la trazabilidad de sus reservas.
 */
export default function GestionUsuarios({ sesion }: { sesion: Sesion }) {
  const [usuarios, setUsuarios] = useState<Usuario[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    setCargando(true);
    setError(null);
    try {
      setUsuarios(await sesion.api.get<Usuario[]>('/api/usuarios'));
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setCargando(false);
    }
  }, [sesion.api]);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  async function cambiarEstado(usuario: Usuario) {
    const activar = !usuario.activo;
    setError(null);
    setAviso(null);
    try {
      await sesion.api.patch(`/api/usuarios/${usuario.id}/estado`, { activo: activar });
      setAviso(`${usuario.nombre} quedo ${activar ? 'activo' : 'inactivo'}.`);
      await cargar();
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    }
  }

  return (
    <div className="pila">
      {error && <div className="aviso aviso-error">{error}</div>}
      {aviso && <div className="aviso aviso-exito">{aviso}</div>}

      <div className="tarjeta">
        <div className="tarjeta-cabecera">
          <div>
            <h2 className="tarjeta-titulo">Usuarios registrados</h2>
            <p className="tarjeta-sub">
              {usuarios.filter((u) => u.activo).length} activos de {usuarios.length}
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
        ) : (
          <div className="tabla-envoltura">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Nombre</th>
                  <th>Correo</th>
                  <th>Telefono</th>
                  <th>Rol</th>
                  <th>Estado</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {usuarios.map((usuario) => {
                  const esUnoMismo = usuario.id === sesion.usuario.id;
                  return (
                    <tr key={usuario.id}>
                      <td style={{ fontWeight: 550 }}>
                        {usuario.nombre}
                        {esUnoMismo && (
                          <span className="insignia insignia-info" style={{ marginLeft: 8 }}>
                            Usted
                          </span>
                        )}
                      </td>
                      <td className="pequeno">{usuario.email}</td>
                      <td className="pequeno silencio">{usuario.telefono ?? '-'}</td>
                      <td>
                        <span
                          className={`insignia ${usuario.rol === 'ADMINISTRADOR' ? 'insignia-marca' : 'insignia-neutra'}`}
                        >
                          {usuario.rol === 'ADMINISTRADOR' ? 'Administrador' : 'Usuario final'}
                        </span>
                      </td>
                      <td>
                        <span
                          className={`insignia ${usuario.activo ? 'insignia-exito' : 'insignia-peligro'}`}
                        >
                          {usuario.activo ? 'Activo' : 'Inactivo'}
                        </span>
                      </td>
                      <td style={{ textAlign: 'right' }}>
                        <button
                          type="button"
                          className={`btn btn-sm ${usuario.activo ? 'btn-peligro' : ''}`}
                          disabled={esUnoMismo && usuario.activo}
                          title={
                            esUnoMismo && usuario.activo
                              ? 'Un administrador no puede inactivar su propia cuenta'
                              : undefined
                          }
                          onClick={() => void cambiarEstado(usuario)}
                        >
                          {usuario.activo ? 'Inactivar' : 'Activar'}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
