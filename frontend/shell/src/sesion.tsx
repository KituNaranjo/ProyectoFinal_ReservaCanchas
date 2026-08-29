import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { crearClienteApi, peticionPublica } from './api';
import type { Sesion, Usuario } from './tipos';

const CLAVE_ALMACEN = 'canchas.sesion';

interface TokenResponse {
  token: string;
  tipo: string;
  expiraEnSegundos: number;
  usuario: Usuario;
}

interface SesionGuardada {
  token: string;
  usuario: Usuario;
  expiraEn: number;
}

interface ContextoSesion {
  sesion: Sesion | null;
  cargando: boolean;
  iniciarSesion: (email: string, password: string) => Promise<void>;
  registrarse: (datos: {
    nombre: string;
    email: string;
    password: string;
    telefono?: string;
  }) => Promise<void>;
  cerrarSesion: () => void;
}

const Contexto = createContext<ContextoSesion | null>(null);

function leerAlmacen(): SesionGuardada | null {
  try {
    const crudo = window.localStorage.getItem(CLAVE_ALMACEN);
    if (!crudo) return null;
    const guardada = JSON.parse(crudo) as SesionGuardada;
    // Un token vencido se descarta en el cliente para no mostrar la
    // aplicacion y recibir un 401 en la primera peticion.
    if (!guardada.token || guardada.expiraEn <= Date.now()) return null;
    return guardada;
  } catch {
    return null;
  }
}

/**
 * Estado de autenticacion del host.
 *
 * El shell es el unico responsable de autenticar: los microfrontends nunca
 * ven el token, solo el cliente HTTP ya configurado.
 */
export function ProveedorSesion({ children }: { children: ReactNode }) {
  const [guardada, setGuardada] = useState<SesionGuardada | null>(null);
  const [cargando, setCargando] = useState(true);

  useEffect(() => {
    setGuardada(leerAlmacen());
    setCargando(false);
  }, []);

  const cerrarSesion = useCallback(() => {
    window.localStorage.removeItem(CLAVE_ALMACEN);
    setGuardada(null);
  }, []);

  const guardar = useCallback((respuesta: TokenResponse) => {
    const nueva: SesionGuardada = {
      token: respuesta.token,
      usuario: respuesta.usuario,
      expiraEn: Date.now() + respuesta.expiraEnSegundos * 1000,
    };
    window.localStorage.setItem(CLAVE_ALMACEN, JSON.stringify(nueva));
    setGuardada(nueva);
  }, []);

  const iniciarSesion = useCallback(
    async (email: string, password: string) => {
      guardar(await peticionPublica<TokenResponse>('/api/auth/login', { email, password }));
    },
    [guardar],
  );

  const registrarse = useCallback(
    async (datos: { nombre: string; email: string; password: string; telefono?: string }) => {
      guardar(await peticionPublica<TokenResponse>('/api/auth/registro', datos));
    },
    [guardar],
  );

  const sesion = useMemo<Sesion | null>(() => {
    if (!guardada) return null;
    return {
      usuario: guardada.usuario,
      esAdministrador: guardada.usuario.rol === 'ADMINISTRADOR',
      api: crearClienteApi(guardada.token, cerrarSesion),
      cerrarSesion,
    };
  }, [guardada, cerrarSesion]);

  const valor = useMemo<ContextoSesion>(
    () => ({ sesion, cargando, iniciarSesion, registrarse, cerrarSesion }),
    [sesion, cargando, iniciarSesion, registrarse, cerrarSesion],
  );

  return <Contexto.Provider value={valor}>{children}</Contexto.Provider>;
}

export function useSesion(): ContextoSesion {
  const contexto = useContext(Contexto);
  if (!contexto) {
    throw new Error('useSesion debe usarse dentro de <ProveedorSesion>');
  }
  return contexto;
}
