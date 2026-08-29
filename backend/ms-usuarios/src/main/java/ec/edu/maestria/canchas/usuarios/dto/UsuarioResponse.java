package ec.edu.maestria.canchas.usuarios.dto;

import ec.edu.maestria.canchas.usuarios.domain.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Datos publicos de un usuario (nunca incluye la contrasena)")
public record UsuarioResponse(Long id,
                              String nombre,
                              String email,
                              String telefono,
                              boolean activo,
                              String rol,
                              LocalDateTime fechaCreacion) {

    public static UsuarioResponse desde(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getTelefono(),
                usuario.isActivo(),
                usuario.getRol().getCodigo(),
                usuario.getFechaCreacion());
    }
}
