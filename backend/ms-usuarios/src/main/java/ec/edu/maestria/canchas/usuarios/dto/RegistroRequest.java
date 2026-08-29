package ec.edu.maestria.canchas.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos de registro de un nuevo usuario final")
public record RegistroRequest(

        @Schema(example = "Carlos Vera")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar 120 caracteres")
        String nombre,

        @Schema(example = "carlos@gmail.com")
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato valido")
        @Size(max = 180, message = "El email no puede superar 180 caracteres")
        String email,

        @Schema(example = "User123!", description = "Minimo 8 caracteres")
        @NotBlank(message = "La contrasena es obligatoria")
        @Size(min = 8, max = 72, message = "La contrasena debe tener entre 8 y 72 caracteres")
        String password,

        @Schema(example = "0999000002")
        @Pattern(regexp = "^$|^[0-9+()\\s-]{7,30}$", message = "El telefono no tiene un formato valido")
        String telefono) {
}
