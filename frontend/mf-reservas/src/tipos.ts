/**
 * Contrato con el shell (host).
 *
 * Copia identica del contrato publicado por el host. Se replica en cada
 * microfrontend a proposito: son tipos puros, sin codigo ejecutable, de modo
 * que ningun remote necesita compilar contra el shell para desplegarse.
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

// ------------------------- modelos propios del dominio de reservas ---------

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

export type EstadoBloque = 'DISPONIBLE' | 'OCUPADO' | 'BLOQUEADO' | 'NO_DISPONIBLE';

export interface BloqueHorario {
  horaInicio: string;
  horaFin: string;
  estado: EstadoBloque;
  detalle?: string;
  reservaId?: number;
  esMia?: boolean;
}

export interface Disponibilidad {
  canchaId: number;
  canchaNombre: string;
  deporteCodigo: string;
  deporteNombre: string;
  fecha: string;
  horaApertura: string;
  horaCierre: string;
  duracionBloqueMinutos: number;
  bloquesDisponibles: number;
  bloques: BloqueHorario[];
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
