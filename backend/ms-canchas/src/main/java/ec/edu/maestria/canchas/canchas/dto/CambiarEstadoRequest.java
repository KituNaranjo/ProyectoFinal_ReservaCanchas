package ec.edu.maestria.canchas.canchas.dto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Activacion o inactivacion de una cancha")
public record CambiarEstadoRequest(
        @Schema(example = "false")
        @NotNull(message = "Debe indicar el estado activa") Boolean activa) {
}
