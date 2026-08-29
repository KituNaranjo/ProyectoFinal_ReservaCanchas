package ec.edu.maestria.canchas.usuarios.security;

public record UsuarioAutenticado(Long id, String email, String nombre, String rol) {

    public boolean esAdministrador() {
        return "ADMINISTRADOR".equals(rol);
    }
}
