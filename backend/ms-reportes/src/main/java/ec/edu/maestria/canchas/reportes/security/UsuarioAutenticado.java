package ec.edu.maestria.canchas.reportes.security;

/** Identidad extraida del token JWT emitido por ms-usuarios. */
public record UsuarioAutenticado(Long id, String email, String nombre, String rol) {

    public boolean esAdministrador() {
        return "ADMINISTRADOR".equals(rol);
    }
}
