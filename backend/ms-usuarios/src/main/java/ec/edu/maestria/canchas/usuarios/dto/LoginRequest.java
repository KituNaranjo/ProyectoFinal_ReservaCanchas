package ec.edu.maestria.canchas.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciales de acceso")
public record LoginRequest(

        @Schema(example = "admin@canchasya.com")
        @NotBlank(message = "El email es obligatorio")
        String email,

        @Schema(example = "Admin123!")
        @NotBlank(message = "La contrasena es obligatoria")
        String password) {
}
