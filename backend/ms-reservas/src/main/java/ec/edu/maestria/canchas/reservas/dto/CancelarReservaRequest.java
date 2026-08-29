package ec.edu.maestria.canchas.reservas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Motivo opcional de la cancelacion")
public record CancelarReservaRequest(
        @Schema(example = "Mantenimiento imprevisto de la cancha")
        @Size(max = 200, message = "El motivo no puede superar 200 caracteres")
        String motivo) {
}
