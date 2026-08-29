/**
 * Fotografias reales de las canchas del complejo.
 *
 * <p>Se importan como modulo para que el empaquetador les ponga hash y las
 * sirva desde el propio remote (assetPrefix), de modo que el shell las carga
 * sin depender de rutas externas.</p>
 *
 * <p>El catalogo de canchas no lleva foto en base de datos: el mapa se indexa
 * por el nombre de la cancha normalizado, y las canchas que no tienen foto
 * caen en el esquema dibujado de {@link LaminaCancha}.</p>
 */
import basketColiseo from '../imagenes/basket_coliseo.jpg';
import padelCristal from '../imagenes/padel_cristal.jpg';
import padelPanoramica from '../imagenes/padel_panoramiza.jpg';
import tenisPolvo from '../imagenes/tenis_polvo.jpg';
import tenisRapida from '../imagenes/tenis_rapida.jpg';

/** Minusculas, sin acentos y sin signos: 'Padel 2 - Panoramica' -> 'padel 2 panoramica'. */
function normalizar(nombre: string): string {
  return nombre
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, ' ')
    .trim();
}

const FOTOS: Record<string, string> = {
  'padel 1 cristal': padelCristal,
  'padel 2 panoramica': padelPanoramica,
  'tenis 1 polvo': tenisPolvo,
  'tenis 2 rapida': tenisRapida,
  'basquet coliseo': basketColiseo,
};

/** Devuelve la foto de la cancha, o undefined si todavia no tiene una. */
export function fotoDeCancha(nombre: string): string | undefined {
  return FOTOS[normalizar(nombre)];
}
