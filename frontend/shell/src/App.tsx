import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './componentes/Layout';
import RemotoMF from './componentes/RemotoMF';
import Login from './paginas/Login';
import NoEncontrado from './paginas/NoEncontrado';
import { useSesion } from './sesion';

/**
 * Enrutado del host.
 *
 * Cada ruta funcional delega en un microfrontend remoto que se carga bajo
 * demanda: hasta que el usuario no entra en /reportes, el bundle de
 * mf-reportes no se descarga.
 */
export default function App() {
  const { sesion, cargando } = useSesion();

  if (cargando) {
    return (
      <div className="vacio" style={{ paddingTop: '25vh' }}>
        <span className="cargando" /> <span style={{ marginLeft: 8 }}>Cargando aplicacion...</span>
      </div>
    );
  }

  if (!sesion) {
    return <Login />;
  }

  return (
    <Layout>
      <Routes>
        <Route path="/" element={<Navigate to="/reservas" replace />} />

        <Route
          path="/reservas/*"
          element={
            <RemotoMF
              nombre="mf-reservas"
              cargar={() => import('mf_reservas/App')}
              sesion={sesion}
            />
          }
        />

        <Route
          path="/administracion/*"
          element={
            sesion.esAdministrador ? (
              <RemotoMF
                nombre="mf-administracion"
                cargar={() => import('mf_administracion/App')}
                sesion={sesion}
              />
            ) : (
              <Navigate to="/reservas" replace />
            )
          }
        />

        <Route
          path="/reportes/*"
          element={
            sesion.esAdministrador ? (
              <RemotoMF
                nombre="mf-reportes"
                cargar={() => import('mf_reportes/App')}
                sesion={sesion}
              />
            ) : (
              <Navigate to="/reservas" replace />
            )
          }
        />

        <Route path="*" element={<NoEncontrado />} />
      </Routes>
    </Layout>
  );
}
