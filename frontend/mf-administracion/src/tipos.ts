/**
 * Contrato con el shell (host) mas los modelos del dominio administrativo.
 *
 * La parte del contrato es copia identica de la publicada por el host: son
 * tipos puros, de modo que este remote no necesita compilar contra el shell.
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

// ------------------------ modelos del dominio administrativo ---------------

export interface Deporte {
  id: number;
  codigo: string;
  nombre: string;
}

export interface Cancha {
  id: number;
  nombre: string;
  deporteCodigo: string;
  deporteNombre: string;
  horaApertura: string;
  horaCierre: string;
  duracionBloqueMinutos: number;
  ubicacion?: string | null;
  activa: boolean;
}

export interface FormularioCancha {
  nombre: string;
  deporteCodigo: string;
  horaApertura: string;
  horaCierre: string;
  duracionBloqueMinutos: number;
  ubicacion: string;
}

export interface Bloqueo {
  id: number;
  canchaId: number;
  fecha: string;
  horaInicio: string;
  horaFin: string;
  motivo: string;
}

export type EstadoReserva = 'CONFIRMADA' | 'CANCELADA' | 'FINALIZADA';

export interface Reserva {
  id: number;
  canchaId: number;
  canchaNombre: string;
  deporteCodigo: string;
  usuarioId: number;
  usuarioEmail: string;
  fecha: string;
  horaInicio: string;
  horaFin: string;
  estado: EstadoReserva;
  fechaCreacion: string;
  fechaCancelacion?: string | null;
  canceladaPor?: string | null;
  motivoCancelacion?: string | null;
  cancelable: boolean;
}
