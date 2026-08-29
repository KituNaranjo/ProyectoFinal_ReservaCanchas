import { fotoDeCancha } from './fotosCanchas';

export default function LaminaCancha({ deporte, nombre }: { deporte: string; nombre: string }) {
  const foto = fotoDeCancha(nombre);
  if (foto) {
    return <img className="cancha-foto" src={foto} alt={`Cancha ${nombre}`} loading="lazy" />;
  }

  const comun = {
    fill: 'none',
    stroke: '#14161b',
    strokeWidth: 2.4,
    strokeLinecap: 'round' as const,
    strokeLinejoin: 'round' as const,
  };

  if (deporte === 'BASQUET') {
    return (
      <svg viewBox="0 0 160 100" width="126" height="79" role="img" aria-label="Cancha de basquet">
        <g {...comun}>
          <rect x="6" y="8" width="148" height="84" />
          <path d="M80 8v84" />
          <circle cx="80" cy="50" r="15" />
          <rect x="6" y="30" width="30" height="40" />
          <rect x="124" y="30" width="30" height="40" />
          <path d="M36 35a17 17 0 0 1 0 30M124 35a17 17 0 0 0 0 30" />
          <path d="M6 38v24M154 38v24" strokeWidth={4} />
        </g>
      </svg>
    );
  }

  if (deporte === 'TENIS') {
    return (
      <svg viewBox="0 0 160 100" width="126" height="79" role="img" aria-label="Cancha de tenis">
        <g {...comun}>
          <rect x="6" y="8" width="148" height="84" />
          <rect x="20" y="8" width="120" height="84" />
          <path d="M80 8v84" strokeDasharray="4 4" />
          <path d="M46 20v60M114 20v60" />
          <path d="M46 50h68" />
          <path d="M80 4v92" strokeWidth={4} />
        </g>
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 160 100" width="126" height="79" role="img" aria-label="Cancha de padel">
      <g {...comun}>
        <rect x="6" y="8" width="148" height="84" />
        <path d="M80 4v92" strokeWidth={4} />
        <path d="M34 8v84M126 8v84" />
        <path d="M34 50h92" />
        <path d="M6 8h28M126 8h28M6 92h28M126 92h28" strokeWidth={5} />
      </g>
    </svg>
  );
}
