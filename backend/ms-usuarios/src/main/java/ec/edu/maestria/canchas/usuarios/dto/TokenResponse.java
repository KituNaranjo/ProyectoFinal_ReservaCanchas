package ec.edu.maestria.canchas.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Token de acceso emitido tras un login o registro exitoso")
public record TokenResponse(@Schema(example = "eyJhbGciOiJIUzI1NiJ9...") String token,
                            @Schema(example = "Bearer") String tipo,
                            @Schema(example = "28800") long expiraEnSegundos,
                            UsuarioResponse usuario) {

    public static TokenResponse de(String token, long expiraEnSegundos, UsuarioResponse usuario) {
        return new TokenResponse(token, "Bearer", expiraEnSegundos, usuario);
    }
}
