import { ErrorApi } from './tipos';

/** Fecha de hoy en formato ISO corto (YYYY-MM-DD), en hora local. */
export function hoyIso(): string {
  const ahora = new Date();
  const desfase = ahora.getTimezoneOffset() * 60000;
  return new Date(ahora.getTime() - desfase).toISOString().slice(0, 10);
}

/** Convierte 2026-09-01 en "martes, 1 de septiembre de 2026". */
export function fechaLarga(iso: string): string {
  const [anio, mes, dia] = iso.split('-').map(Number);
  return new Date(anio, mes - 1, dia).toLocaleDateString('es-EC', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });
}

/** Convierte 2026-09-01 en "1 sep 2026". */
export function fechaCorta(iso: string): string {
  const [anio, mes, dia] = iso.split('-').map(Number);
  return new Date(anio, mes - 1, dia).toLocaleDateString('es-EC', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  });
}

/** Extrae un mensaje legible de cualquier fallo, venga o no de la API. */
export function mensajeDeError(fallo: unknown): string {
  if (fallo instanceof ErrorApi) return fallo.message;
  if (fallo instanceof Error) return fallo.message;
  return 'Ocurrio un error inesperado';
}
