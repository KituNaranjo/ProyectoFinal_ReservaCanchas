import {
  Component,
  Suspense,
  lazy,
  useMemo,
  type ComponentType,
  type ErrorInfo,
  type ReactNode,
} from 'react';
import type { Sesion } from '../tipos';

interface PropsRemoto {
  /** Nombre del microfrontend, usado en los mensajes de diagnostico. */
  nombre: string;
  /** Import dinamico del modulo remoto expuesto por Module Federation. */
  cargar: () => Promise<{ default: ComponentType<{ sesion: Sesion }> }>;
  sesion: Sesion;
}

/**
 * Monta un microfrontend remoto de forma aislada.
 *
 * El aislamiento importa: si un remote no esta desplegado o falla al cargar,
 * el shell debe seguir funcionando y explicar que modulo fallo, en lugar de
 * dejar la pantalla en blanco.
 */
export default function RemotoMF({ nombre, cargar, sesion }: PropsRemoto) {
  const Remoto = useMemo(() => lazy(cargar), [cargar]);

  return (
    <LimiteDeError nombre={nombre}>
      <Suspense fallback={<Cargando nombre={nombre} />}>
        <Remoto sesion={sesion} />
      </Suspense>
    </LimiteDeError>
  );
}

function Cargando({ nombre }: { nombre: string }) {
  return (
    <div className="vacio">
      <span className="cargando" />
      <div style={{ marginTop: 10 }}>Cargando el microfrontend {nombre}...</div>
    </div>
  );
}

interface PropsLimite {
  nombre: string;
  children: ReactNode;
}

interface EstadoLimite {
  error: Error | null;
}

class LimiteDeError extends Component<PropsLimite, EstadoLimite> {
  state: EstadoLimite = { error: null };

  static getDerivedStateFromError(error: Error): EstadoLimite {
    return { error };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error(`[shell] Fallo el microfrontend ${this.props.nombre}`, error, info);
  }

  render() {
    const { error } = this.state;
    if (!error) {
      return this.props.children;
    }
    return (
      <div className="tarjeta">
        <div className="tarjeta-cuerpo pila">
          <div>
            <h2>No se pudo cargar el modulo {this.props.nombre}</h2>
            <p className="silencio pequeno" style={{ marginTop: 6 }}>
              El shell sigue operativo. Este microfrontend se despliega de forma independiente:
              compruebe que su servidor este en ejecucion y vuelva a intentarlo.
            </p>
          </div>
          <div className="aviso aviso-error">
            <code style={{ fontFamily: 'var(--fuente-mono)', fontSize: '0.82rem' }}>
              {error.message}
            </code>
          </div>
          <div>
            <button type="button" className="btn btn-primario" onClick={() => window.location.reload()}>
              Reintentar
            </button>
          </div>
        </div>
      </div>
    );
  }
}
