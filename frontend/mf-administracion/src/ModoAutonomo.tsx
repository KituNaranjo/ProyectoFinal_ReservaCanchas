import { useState, type FormEvent, type ReactNode } from 'react';
import { autenticar, crearClienteApi } from './api';
import type { Sesion } from './tipos';
import { mensajeDeError } from './utilidades';

/**
 * Envoltura para ejecutar el microfrontend de forma INDEPENDIENTE.
 *
 * Es la prueba practica de que el modulo se desarrolla y se despliega por su
 * cuenta: levantado en su propio puerto pide credenciales, construye la misma
 * sesion que le daria el shell y monta exactamente el mismo componente.
 * Este archivo NO forma parte de lo que se expone via Module Federation.
 */
export default function ModoAutonomo({
  titulo,
  children,
}: {
  titulo: string;
  children: (sesion: Sesion) => ReactNode;
}) {
  const [sesion, setSesion] = useState<Sesion | null>(null);
  const [email, setEmail] = useState('admin@canchas.com');
  const [password, setPassword] = useState('Admin123!');
  const [error, setError] = useState<string | null>(null);
  const [entrando, setEntrando] = useState(false);

  async function entrar(evento: FormEvent) {
    evento.preventDefault();
    setError(null);
    setEntrando(true);
    try {
      const respuesta = await autenticar(email.trim(), password);
      setSesion({
        usuario: respuesta.usuario,
        esAdministrador: respuesta.usuario.rol === 'ADMINISTRADOR',
        api: crearClienteApi(respuesta.token),
        cerrarSesion: () => setSesion(null),
      });
    } catch (fallo) {
      setError(mensajeDeError(fallo));
    } finally {
      setEntrando(false);
    }
  }

  if (sesion) {
    return (
      <div className="contenedor" style={{ padding: '1.5rem 1.25rem 3rem' }}>
        <div className="aviso aviso-info" style={{ marginBottom: '1.25rem' }}>
          <strong>Modo autonomo.</strong> Este microfrontend se esta ejecutando fuera del shell,
          con una sesion propia de {sesion.usuario.email}.{' '}
          <button
            type="button"
            className="btn btn-sm"
            style={{ marginLeft: 8 }}
            onClick={sesion.cerrarSesion}
          >
            Salir
          </button>
        </div>
        {children(sesion)}
      </div>
    );
  }

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: '2rem 1rem' }}>
      <form className="tarjeta" style={{ width: '100%', maxWidth: 380 }} onSubmit={entrar}>
        <div className="tarjeta-cabecera">
          <div>
            <h2 className="tarjeta-titulo">{titulo}</h2>
            <p className="tarjeta-sub">Ejecucion independiente del shell</p>
          </div>
        </div>
        <div className="tarjeta-cuerpo pila" style={{ gap: '0.9rem' }}>
          <div className="campo">
            <label htmlFor="email">Correo</label>
            <input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          </div>
          <div className="campo">
            <label htmlFor="password">Contrasena</label>
            <input
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </div>
          {error && <div className="aviso aviso-error">{error}</div>}
          <button type="submit" className="btn btn-primario btn-bloque" disabled={entrando}>
            {entrando && <span className="cargando" />} Entrar
          </button>
        </div>
      </form>
    </div>
  );
}
