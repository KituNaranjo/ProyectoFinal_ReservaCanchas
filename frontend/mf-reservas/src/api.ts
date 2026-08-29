import { ErrorApi, type ClienteApi, type Parametros } from './tipos';

/**
 * Cliente HTTP usado UNICAMENTE en modo autonomo.
 *
 * Cuando el microfrontend se ejecuta dentro del shell, el cliente lo entrega
 * el host a traves de la sesion; este archivo existe para que el modulo se
 * pueda levantar y probar por si solo durante el desarrollo.
 */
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

async function procesar<T>(respuesta: Response): Promise<T> {
  if (respuesta.status === 204) return undefined as T;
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

export function crearClienteApi(token: string): ClienteApi {
  async function peticion<T>(
    metodo: string,
    ruta: string,
    cuerpo?: unknown,
    parametros?: Parametros,
  ): Promise<T> {
    const respuesta = await fetch(construirUrl(ruta, parametros), {
      method: metodo,
      headers: {
        Authorization: `Bearer ${token}`,
        ...(cuerpo !== undefined ? { 'Content-Type': 'application/json' } : {}),
      },
      body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined,
    });
    return procesar<T>(respuesta);
  }

  return {
    get: (ruta, parametros) => peticion('GET', ruta, undefined, parametros),
    post: (ruta, cuerpo) => peticion('POST', ruta, cuerpo ?? {}),
    put: (ruta, cuerpo) => peticion('PUT', ruta, cuerpo ?? {}),
    patch: (ruta, cuerpo) => peticion('PATCH', ruta, cuerpo ?? {}),
    delete: (ruta) => peticion('DELETE', ruta),
  };
}

export async function autenticar(email: string, password: string) {
  const respuesta = await fetch(construirUrl('/api/auth/login'), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  });
  return procesar<{ token: string; usuario: import('./tipos').Usuario }>(respuesta);
}
