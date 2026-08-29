package ec.edu.maestria.canchas.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Activacion o inactivacion de un usuario")
public record CambiarEstadoRequest(
        @Schema(example = "false")
        @NotNull(message = "Debe indicar el estado activo") Boolean activo) {
}
