import { useState } from 'react';
import Disponibilidad from './paginas/Disponibilidad';
import MisReservas from './paginas/MisReservas';
import type { Sesion } from './tipos';
import './estilos.css';

type Vista = 'reservar' | 'mias';

/**
 * Punto de entrada del microfrontend, expuesto via Module Federation.
 *
 * Recibe la sesion desde el host: el remote nunca gestiona el token ni conoce
 * la URL del gateway, solo consume el cliente HTTP que se le entrega.
 */
export default function App({ sesion }: { sesion: Sesion }) {
  const [vista, setVista] = useState<Vista>('reservar');
  const [recarga, setRecarga] = useState(0);

  // El usuario final es quien reserva; el administrador entra en modo consulta
  // porque la matriz de permisos no le permite crear reservas.
  const puedeReservar = !sesion.esAdministrador;

  return (
    <div className="pila">
      <div className="fila-entre">
        <div>
          <h1>Reservas</h1>
          <p className="silencio pequeno" style={{ margin: 0 }}>
            Consulte la disponibilidad por cancha y fecha, y gestione sus reservas.
          </p>
        </div>
        <span className="sello-mf" title="Microfrontend remoto cargado via Module Federation">mf-reservas</span>
      </div>

      <div className="pestanas">
        <button
          type="button"
          className={`pestana ${vista === 'reservar' ? 'pestana-activa' : ''}`}
          onClick={() => setVista('reservar')}
        >
          Consultar disponibilidad
        </button>
        <button
          type="button"
          className={`pestana ${vista === 'mias' ? 'pestana-activa' : ''}`}
          onClick={() => setVista('mias')}
        >
          Mis reservas
        </button>
      </div>

      {vista === 'reservar' ? (
        <Disponibilidad
          sesion={sesion}
          puedeReservar={puedeReservar}
          alReservar={() => setRecarga((n) => n + 1)}
        />
      ) : (
        <MisReservas sesion={sesion} recarga={recarga} />
      )}
    </div>
  );
}
