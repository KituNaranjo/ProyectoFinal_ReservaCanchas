package ec.edu.maestria.canchas.usuarios.security;

/**
 * Identidad extraida del token JWT. Es el {@code principal} de la peticion y se
 * inyecta en los controladores con {@code @AuthenticationPrincipal}.
 */
public record UsuarioAutenticado(Long id, String email, String nombre, String rol) {

    public boolean esAdministrador() {
        return "ADMINISTRADOR".equals(rol);
    }
}
