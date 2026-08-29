/**
 * Contrato entre el shell (host) y los microfrontends remotos.
 *
 * Este archivo se replica de forma identica en cada remote. Es el unico
 * acoplamiento entre modulos y esta escrito a proposito como tipos puros:
 * ningun remote importa codigo del shell, solo respeta esta forma.
 */

export type CodigoRol = 'ADMINISTRADOR' | 'USUARIO_FINAL';

export interface Usuario {
  id: number;
  nombre: string;
  email: string;
  telefono?: string | null;
  activo: boolean;
  rol: CodigoRol;
  fechaCreacion?: string;
}

/** Error de la API ya normalizado: todos los microservicios responden asi. */
export class ErrorApi extends Error {
  constructor(
    readonly estado: number,
    mensaje: string,
    readonly detalles: string[] = [],
  ) {
    super(mensaje);
    this.name = 'ErrorApi';
  }
}

export type Parametros = Record<string, string | number | boolean | undefined | null>;

/**
 * Cliente HTTP que el shell entrega a los remotes.
 *
 * De esta forma los microfrontends no conocen la URL del gateway ni gestionan
 * el token: solo consumen rutas de la API.
 */
export interface ClienteApi {
  get<T>(ruta: string, parametros?: Parametros): Promise<T>;
  post<T>(ruta: string, cuerpo?: unknown): Promise<T>;
  put<T>(ruta: string, cuerpo?: unknown): Promise<T>;
  patch<T>(ruta: string, cuerpo?: unknown): Promise<T>;
  delete<T>(ruta: string): Promise<T>;
}

/** Sesion inyectada por el host en cada microfrontend remoto. */
export interface Sesion {
  usuario: Usuario;
  esAdministrador: boolean;
  api: ClienteApi;
  cerrarSesion: () => void;
}
