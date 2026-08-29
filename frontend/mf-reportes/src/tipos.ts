/**
 * Contrato con el shell (host) mas los modelos de los reportes.
 *
 * La parte del contrato es copia identica de la publicada por el host.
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

// ------------------------------ modelos de los reportes --------------------

export interface OcupacionCancha {
  canchaId: number;
  canchaNombre: string;
  deporteCodigo: string;
  activa: boolean;
  reservas: number;
  horasReservadas: number;
  horasDisponibles: number;
  porcentajeOcupacion: number;
}

export interface Ocupacion {
  desde: string;
  hasta: string;
  diasDelPeriodo: number;
  horasReservadasTotales: number;
  horasDisponiblesTotales: number;
  porcentajeOcupacionGlobal: number;
  canchas: OcupacionCancha[];
}

export interface PuntoSerie {
  fecha: string;
  reservas: number;
  cancelaciones: number;
}

export interface PuntoCategoria {
  etiqueta: string;
  reservas: number;
}

export interface ReservasPorPeriodo {
  desde: string;
  hasta: string;
  totalReservas: number;
  porDia: PuntoSerie[];
  porDeporte: PuntoCategoria[];
  porCancha: PuntoCategoria[];
}

export interface Cancelaciones {
  desde: string;
  hasta: string;
  totalCancelaciones: number;
  totalReservasRegistradas: number;
  tasaCancelacion: number;
  porCancha: {
    canchaId: number;
    canchaNombre: string;
    deporteCodigo: string;
    cancelaciones: number;
  }[];
  porDia: { fecha: string; cancelaciones: number }[];
}

export interface Demanda {
  desde: string;
  hasta: string;
  mayorDemanda: OcupacionCancha[];
  menorDemanda: OcupacionCancha[];
}

export interface Tablero {
  desde: string;
  hasta: string;
  ocupacion: Ocupacion;
  reservasPorPeriodo: ReservasPorPeriodo;
  cancelaciones: Cancelaciones;
  demanda: Demanda;
}
