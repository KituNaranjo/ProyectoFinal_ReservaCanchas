import basketColiseo from '../imagenes/basket_coliseo.jpg';
import padelCristal from '../imagenes/padel_cristal.jpg';
import padelPanoramica from '../imagenes/padel_panoramiza.jpg';
import tenisPolvo from '../imagenes/tenis_polvo.jpg';
import tenisRapida from '../imagenes/tenis_rapida.jpg';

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

export function fotoDeCancha(nombre: string): string | undefined {
  return FOTOS[normalizar(nombre)];
}
