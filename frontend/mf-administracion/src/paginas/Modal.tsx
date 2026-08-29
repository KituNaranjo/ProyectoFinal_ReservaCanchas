import type { ReactNode } from 'react';

/**
 * Dialogo modal minimo.
 *
 * Se implementa a mano en lugar de anadir una libreria de UI: mantiene el
 * bundle del remote pequeno, que es justamente una de las ventajas que se
 * busca al separar los microfrontends.
 */
export default function Modal({
  titulo,
  subtitulo,
  ancho = 560,
  alCerrar,
  children,
}: {
  titulo: string;
  subtitulo?: string;
  ancho?: number;
  alCerrar: () => void;
  children: ReactNode;
}) {
  return (
    <div
      role="presentation"
      onClick={alCerrar}
      style={{
        position: 'fixed',
        inset: 0,
        background: 'rgba(15, 23, 42, 0.45)',
        display: 'grid',
        placeItems: 'center',
        padding: '1.25rem',
        zIndex: 50,
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={titulo}
        onClick={(e) => e.stopPropagation()}
        className="tarjeta"
        style={{
          width: '100%',
          maxWidth: ancho,
          maxHeight: '90vh',
          overflowY: 'auto',
          boxShadow: 'var(--sombra-lg)',
        }}
      >
        <div className="tarjeta-cabecera">
          <div>
            <h2 className="tarjeta-titulo">{titulo}</h2>
            {subtitulo && <p className="tarjeta-sub">{subtitulo}</p>}
          </div>
          <button type="button" className="btn btn-sm" onClick={alCerrar} aria-label="Cerrar">
            Cerrar
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}
