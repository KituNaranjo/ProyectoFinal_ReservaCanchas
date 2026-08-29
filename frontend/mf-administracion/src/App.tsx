import { useState } from 'react';
import GestionCanchas from './paginas/GestionCanchas';
import GestionReservas from './paginas/GestionReservas';
import GestionUsuarios from './paginas/GestionUsuarios';
import type { Sesion } from './tipos';
import './estilos.css';

type Vista = 'canchas' | 'reservas' | 'usuarios';

/**
 * Punto de entrada del microfrontend de administracion, expuesto via
 * Module Federation.
 *
 * Todas sus operaciones exigen rol ADMINISTRADOR; el shell ya impide llegar
 * aqui con otro rol, y el backend lo vuelve a validar en cada endpoint.
 */
export default function App({ sesion }: { sesion: Sesion }) {
  const [vista, setVista] = useState<Vista>('canchas');

  if (!sesion.esAdministrador) {
    return (
      <div className="aviso aviso-error">
        Este modulo esta reservado al rol Administrador.
      </div>
    );
  }

  return (
    <div className="pila">
      <div className="fila-entre">
        <div>
          <h1>Administracion</h1>
          <p className="silencio pequeno" style={{ margin: 0 }}>
            Catalogo de canchas, bloqueos de mantenimiento, reservas y usuarios.
          </p>
        </div>
        <span className="sello-mf" title="Microfrontend remoto cargado via Module Federation">mf-administracion</span>
      </div>

      <div className="pestanas">
        <button
          type="button"
          className={`pestana ${vista === 'canchas' ? 'pestana-activa' : ''}`}
          onClick={() => setVista('canchas')}
        >
          Canchas y mantenimiento
        </button>
        <button
          type="button"
          className={`pestana ${vista === 'reservas' ? 'pestana-activa' : ''}`}
          onClick={() => setVista('reservas')}
        >
          Reservas
        </button>
        <button
          type="button"
          className={`pestana ${vista === 'usuarios' ? 'pestana-activa' : ''}`}
          onClick={() => setVista('usuarios')}
        >
          Usuarios
        </button>
      </div>

      {vista === 'canchas' && <GestionCanchas sesion={sesion} />}
      {vista === 'reservas' && <GestionReservas sesion={sesion} />}
      {vista === 'usuarios' && <GestionUsuarios sesion={sesion} />}
    </div>
  );
}
