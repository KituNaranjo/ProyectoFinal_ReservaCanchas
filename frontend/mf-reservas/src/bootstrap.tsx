import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import App from './App';
import ModoAutonomo from './ModoAutonomo';
import './estilos.css';

/**
 * Entrada de desarrollo del remote (puerto 3001).
 *
 * Dentro del shell este archivo no se ejecuta nunca: el host importa
 * directamente ./App a traves de Module Federation.
 */
const contenedor = document.getElementById('root');
if (!contenedor) {
  throw new Error('No se encontro el elemento #root en el documento');
}

createRoot(contenedor).render(
  <StrictMode>
    <ModoAutonomo titulo="mf-reservas">{(sesion) => <App sesion={sesion} />}</ModoAutonomo>
  </StrictMode>,
);
