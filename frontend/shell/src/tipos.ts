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
export interface ClienteApi {
  get<T>(ruta: string, parametros?: Parametros): Promise<T>;
  post<T>(ruta: string, cuerpo?: unknown): Promise<T>;
  put<T>(ruta: string, cuerpo?: unknown): Promise<T>;
  patch<T>(ruta: string, cuerpo?: unknown): Promise<T>;
  delete<T>(ruta: string): Promise<T>;
}
export interface Sesion {
  usuario: Usuario;
  esAdministrador: boolean;
  api: ClienteApi;
  cerrarSesion: () => void;
}
