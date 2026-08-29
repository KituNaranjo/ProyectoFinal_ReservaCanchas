package ec.edu.maestria.canchas.reservas.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

@Schema(description = "Solicitud de reserva de un bloque horario")
public record CrearReservaRequest(

        @Schema(example = "1")
        @NotNull(message = "La cancha es obligatoria")
        Long canchaId,

        @Schema(example = "2026-09-01", type = "string")
        @NotNull(message = "La fecha es obligatoria")
        LocalDate fecha,

        @Schema(example = "19:00", type = "string",
                description = "Hora de inicio del bloque; la hora de fin la calcula el servidor")
        @NotNull(message = "La hora de inicio es obligatoria")
        @JsonFormat(pattern = "HH:mm")
        LocalTime horaInicio) {
}
