import { useState, type FormEvent } from 'react';
import { useSesion } from '../sesion';
import { ErrorApi } from '../tipos';
import logo from '../recursos/logo-completo-claro.png';

type Modo = 'login' | 'registro';

export default function Login() {
  const { iniciarSesion, registrarse } = useSesion();
  const [modo, setModo] = useState<Modo>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [nombre, setNombre] = useState('');
  const [telefono, setTelefono] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [detalles, setDetalles] = useState<string[]>([]);
  const [enviando, setEnviando] = useState(false);

  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    setError(null);
    setDetalles([]);
    setEnviando(true);
    try {
      if (modo === 'login') {
        await iniciarSesion(email.trim(), password);
      } else {
        await registrarse({
          nombre: nombre.trim(),
          email: email.trim(),
          password,
          telefono: telefono.trim() || undefined,
        });
      }
    } catch (fallo) {
      if (fallo instanceof ErrorApi) {
        setError(fallo.message);
        setDetalles(fallo.detalles);
      } else {
        setError('Ocurrio un error inesperado al procesar la solicitud');
      }
    } finally {
      setEnviando(false);
    }
  }

  function cambiarModo(nuevo: Modo) {
    setModo(nuevo);
    setError(null);
    setDetalles([]);
  }

  function accesoRapido(correo: string, clave: string) {
    setModo('login');
    setEmail(correo);
    setPassword(clave);
    setError(null);
  }

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'grid',
        placeItems: 'center',
        padding: '2rem 1rem',
        background: 'var(--tinta)',
      }}
    >
      <div style={{ width: '100%', maxWidth: 420 }} className="pila">
        <div style={{ color: '#fff', textAlign: 'center' }}>
          <h1 style={{ margin: 0 }}>
            <img
              src={logo}
              alt="Canchas Ya - Reserva tu cancha aqui"
              style={{
                display: 'block',
                width: 'min(272px, 72%)',
                height: 'auto',
                margin: '0 auto',
                filter: 'drop-shadow(0 18px 34px rgba(255, 204, 0, 0.16))',
              }}
            />
          </h1>
          <p style={{ margin: '1.1rem auto 0', maxWidth: '30ch', color: 'rgba(255,255,255,0.65)' }}>
            Elige el horario que te queda bien y llega listo a jugar.
          </p>
          <div
            style={{
              display: 'flex',
              justifyContent: 'center',
              gap: '0.5rem',
              marginTop: '1rem',
              flexWrap: 'wrap',
            }}
          >
            {['Padel', 'Tenis', 'Basquet'].map((deporte) => (
              <span
                key={deporte}
                style={{
                  border: '1px solid rgba(255,255,255,0.18)',
                  borderRadius: 999,
                  padding: '0.2rem 0.75rem',
                  fontSize: '0.75rem',
                  color: 'var(--amarillo)',
                }}
              >
                {deporte}
              </span>
            ))}
          </div>
        </div>

        <div className="tarjeta" style={{ boxShadow: 'var(--sombra-lg)' }}>
          <div className="tarjeta-cabecera" style={{ padding: 0 }}>
            <div className="pestanas" style={{ width: '100%', borderBottom: 'none' }}>
              <button
                type="button"
                className={`pestana ${modo === 'login' ? 'pestana-activa' : ''}`}
                style={{ flex: 1 }}
                onClick={() => cambiarModo('login')}
              >
                Iniciar sesion
              </button>
              <button
                type="button"
                className={`pestana ${modo === 'registro' ? 'pestana-activa' : ''}`}
                style={{ flex: 1 }}
                onClick={() => cambiarModo('registro')}
              >
                Crear cuenta
              </button>
            </div>
          </div>

          <form className="tarjeta-cuerpo pila" onSubmit={enviar} style={{ gap: '0.9rem' }}>
            {modo === 'registro' && (
              <div className="campo">
                <label htmlFor="nombre">Nombre completo</label>
                <input
                  id="nombre"
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                  required
                  autoComplete="name"
                  placeholder="Carlos Vera"
                />
              </div>
            )}

            <div className="campo">
              <label htmlFor="email">Correo electronico</label>
              <input
                id="email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
                autoComplete="email"
                placeholder="usuario@gmail.com"
              />
            </div>

            <div className="campo">
              <label htmlFor="password">Contrasena</label>
              <input
                id="password"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                minLength={modo === 'registro' ? 8 : undefined}
                autoComplete={modo === 'login' ? 'current-password' : 'new-password'}
                placeholder={modo === 'registro' ? 'Minimo 8 caracteres' : ''}
              />
            </div>

            {modo === 'registro' && (
              <div className="campo">
                <label htmlFor="telefono">Telefono (opcional)</label>
                <input
                  id="telefono"
                  value={telefono}
                  onChange={(e) => setTelefono(e.target.value)}
                  autoComplete="tel"
                  placeholder="0999000000"
                />
              </div>
            )}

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

            <button type="submit" className="btn btn-primario btn-bloque" disabled={enviando}>
              {enviando && <span className="cargando" />}
              {modo === 'login' ? 'Entrar' : 'Crear cuenta y entrar'}
            </button>
          </form>
        </div>

        <div className="tarjeta">
          <div className="tarjeta-cuerpo pila" style={{ gap: '0.6rem', padding: '0.9rem 1.1rem' }}>
            <div className="pequeno silencio" style={{ fontWeight: 600 }}>
              Cuentas de demostracion
            </div>
            <div className="fila" style={{ gap: '0.5rem' }}>
              <button
                type="button"
                className="btn btn-sm"
                onClick={() => accesoRapido('admin@canchasya.com', 'Admin123!')}
              >
                Administrador
              </button>
              <button
                type="button"
                className="btn btn-sm"
                onClick={() => accesoRapido('carlos@gmail.com', 'User123!')}
              >
                Usuario final
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
