import { ErrorApi, type ClienteApi, type Parametros } from './tipos';

/** URL del API Gateway, fijada en tiempo de compilacion (ver rsbuild.config.ts). */
export const URL_API: string = process.env.API_URL || 'http://localhost:8080';

interface RespuestaError {
  mensaje?: string;
  error?: string;
  detalles?: string[];
}

function construirUrl(ruta: string, parametros?: Parametros): string {
  const url = new URL(ruta, URL_API);
  if (parametros) {
    for (const [clave, valor] of Object.entries(parametros)) {
      if (valor !== undefined && valor !== null && valor !== '') {
        url.searchParams.set(clave, String(valor));
      }
    }
  }
  return url.toString();
}

/**
 * Crea un cliente HTTP ligado a un token.
 *
 * @param token          token JWT a enviar en cada peticion
 * @param alExpirarToken se invoca ante un 401 para que el host cierre la sesion
 */
export function crearClienteApi(token: string, alExpirarToken?: () => void): ClienteApi {
  async function peticion<T>(
    metodo: string,
    ruta: string,
    cuerpo?: unknown,
    parametros?: Parametros,
  ): Promise<T> {
    let respuesta: Response;
    try {
      respuesta = await fetch(construirUrl(ruta, parametros), {
        method: metodo,
        headers: {
          Authorization: `Bearer ${token}`,
          ...(cuerpo !== undefined ? { 'Content-Type': 'application/json' } : {}),
        },
        body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined,
      });
    } catch {
      throw new ErrorApi(0, 'No se pudo contactar con el servidor. Verifique que los microservicios esten en ejecucion.');
    }

    if (respuesta.status === 401 && alExpirarToken) {
      alExpirarToken();
    }

    if (respuesta.status === 204) {
      return undefined as T;
    }

    const texto = await respuesta.text();
    const datos = texto ? (JSON.parse(texto) as unknown) : null;

    if (!respuesta.ok) {
      const error = (datos ?? {}) as RespuestaError;
      throw new ErrorApi(
        respuesta.status,
        error.mensaje || error.error || `Error ${respuesta.status}`,
        error.detalles ?? [],
      );
    }
    return datos as T;
  }

  return {
    get: (ruta, parametros) => peticion('GET', ruta, undefined, parametros),
    post: (ruta, cuerpo) => peticion('POST', ruta, cuerpo ?? {}),
    put: (ruta, cuerpo) => peticion('PUT', ruta, cuerpo ?? {}),
    patch: (ruta, cuerpo) => peticion('PATCH', ruta, cuerpo ?? {}),
    delete: (ruta) => peticion('DELETE', ruta),
  };
}

/** Llamada sin token, usada solo por el login y el registro. */
export async function peticionPublica<T>(ruta: string, cuerpo: unknown): Promise<T> {
  let respuesta: Response;
  try {
    respuesta = await fetch(construirUrl(ruta), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(cuerpo),
    });
  } catch {
    throw new ErrorApi(0, 'No se pudo contactar con el servidor. Verifique que los microservicios esten en ejecucion.');
  }

  const texto = await respuesta.text();
  const datos = texto ? (JSON.parse(texto) as unknown) : null;

  if (!respuesta.ok) {
    const error = (datos ?? {}) as RespuestaError;
    throw new ErrorApi(
      respuesta.status,
      error.mensaje || error.error || `Error ${respuesta.status}`,
      error.detalles ?? [],
    );
  }
  return datos as T;
}
