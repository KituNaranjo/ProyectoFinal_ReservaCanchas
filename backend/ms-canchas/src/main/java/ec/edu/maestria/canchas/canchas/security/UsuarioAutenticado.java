package ec.edu.maestria.canchas.canchas.security;

public record UsuarioAutenticado(Long id, String email, String nombre, String rol) {
    public boolean esAdministrador() {
        return "ADMINISTRADOR".equals(rol);
    }
}
