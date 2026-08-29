import { Link } from 'react-router-dom';

export default function NoEncontrado() {
  return (
    <div className="tarjeta">
      <div className="tarjeta-cuerpo centrado" style={{ padding: '3rem 1rem' }}>
        <h2>Pagina no encontrada</h2>
        <p className="silencio" style={{ marginTop: 8 }}>
          La ruta solicitada no corresponde a ningun modulo del sistema.
        </p>
        <Link to="/reservas" className="btn btn-primario" style={{ marginTop: 12 }}>
          Ir a Reservas
        </Link>
      </div>
    </div>
  );
}
