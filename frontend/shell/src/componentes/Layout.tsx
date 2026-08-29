import { NavLink } from 'react-router-dom';
import { useSesion } from '../sesion';
import type { ReactNode } from 'react';

/**
 * Marco comun de la aplicacion: cabecera, navegacion y pie.
 *
 * Es responsabilidad exclusiva del host; los remotes solo aportan el
 * contenido del area principal.
 */
export default function Layout({ children }: { children: ReactNode }) {
  const { sesion, cerrarSesion } = useSesion();
  if (!sesion) return null;

  const { usuario, esAdministrador } = sesion;

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <header
        style={{
          background: '#fff',
          color: 'var(--texto)',
          borderBottom: '1px solid var(--linea)',
          position: 'sticky',
          top: 0,
          zIndex: 10,
        }}
      >
        <div
          className="contenedor fila-entre"
          style={{ paddingTop: '0.75rem', paddingBottom: '0.75rem' }}
        >
          <div
            style={{
              fontSize: '1.15rem',
              fontWeight: 900,
              letterSpacing: '-0.03em',
              textTransform: 'uppercase',
            }}
          >
            <span style={{ fontWeight: 500 }}>Reserva</span>Canchas
          </div>

          <nav className="fila" style={{ gap: '1.6rem' }}>
            <Enlace a="/reservas" texto="Reservas" />
            {esAdministrador && <Enlace a="/administracion" texto="Administracion" />}
            {esAdministrador && <Enlace a="/reportes" texto="Reportes" />}
          </nav>

          <div className="fila" style={{ gap: '0.85rem' }}>
            <div style={{ textAlign: 'right', lineHeight: 1.25 }}>
              <div style={{ fontSize: '0.82rem', fontWeight: 700 }}>{usuario.nombre}</div>
              <div
                style={{
                  fontSize: '0.6rem',
                  fontWeight: 800,
                  letterSpacing: '0.12em',
                  textTransform: 'uppercase',
                  color: 'var(--texto-tenue)',
                }}
              >
                {esAdministrador ? 'Administrador' : 'Usuario final'}
              </div>
            </div>
            <button
              type="button"
              onClick={cerrarSesion}
              style={{
                background: 'var(--amarillo)',
                color: 'var(--tinta)',
                border: 'none',
                borderRadius: 999,
                padding: '0.45rem 1.1rem',
                font: 'inherit',
                fontSize: '0.74rem',
                fontWeight: 800,
                letterSpacing: '0.06em',
                cursor: 'pointer',
              }}
            >
              Cerrar sesion
            </button>
          </div>
        </div>
      </header>

      <main className="contenedor" style={{ flex: 1, padding: '1.75rem 1.5rem 3rem' }}>
        {children}
      </main>

      <footer style={{ borderTop: '1px solid var(--linea)', background: 'var(--superficie)', padding: '1rem 0' }}>
        <div
          className="contenedor fila-entre"
          style={{ fontSize: '0.72rem', letterSpacing: '0.04em', color: 'var(--texto-tenue)' }}
        >
          <span>
            Proyecto integrador · Desarrollo de Aplicaciones Empresariales · Maestria en Ingenieria
            de Software
          </span>
          <span>Shell (host) + 3 microfrontends via Module Federation</span>
        </div>
      </footer>
    </div>
  );
}

function Enlace({ a, texto }: { a: string; texto: string }) {
  return (
    <NavLink
      to={a}
      style={({ isActive }) => ({
        fontSize: '0.74rem',
        fontWeight: 800,
        letterSpacing: '0.11em',
        textTransform: 'uppercase',
        textDecoration: 'none',
        paddingBottom: '0.2rem',
        color: isActive ? 'var(--texto)' : 'var(--texto-suave)',
        borderBottom: isActive ? '3px solid var(--amarillo)' : '3px solid transparent',
      })}
    >
      {texto}
    </NavLink>
  );
}
