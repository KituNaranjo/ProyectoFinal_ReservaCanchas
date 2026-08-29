package ec.edu.maestria.canchas.canchas.dto;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

@Schema(description = "Franja de mantenimiento en la que la cancha no admite reservas")
public record BloqueoRequest(

        @Schema(example = "2026-09-01", type = "string")
        @NotNull(message = "La fecha es obligatoria")
        LocalDate fecha,

        @Schema(example = "14:00", type = "string")
        @NotNull(message = "La hora de inicio es obligatoria")
        @JsonFormat(pattern = "HH:mm")
        LocalTime horaInicio,

        @Schema(example = "17:00", type = "string")
        @NotNull(message = "La hora de fin es obligatoria")
        @JsonFormat(pattern = "HH:mm")
        LocalTime horaFin,

        @Schema(example = "Reacondicionamiento de la superficie")
        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 200, message = "El motivo no puede superar 200 caracteres")
        String motivo) {
}
