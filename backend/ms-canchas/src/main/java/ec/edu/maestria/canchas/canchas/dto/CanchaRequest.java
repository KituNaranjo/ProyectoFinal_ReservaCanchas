package ec.edu.maestria.canchas.canchas.dto;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;

@Schema(description = "Datos para crear o editar una cancha")
public record CanchaRequest(

        @Schema(example = "Padel 4 - Central")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "El nombre no puede superar 80 caracteres")
        String nombre,

        @Schema(example = "PADEL", allowableValues = {"PADEL", "TENIS", "BASQUET"})
        @NotBlank(message = "El deporte es obligatorio")
        String deporteCodigo,

        @Schema(example = "07:00", type = "string")
        @NotNull(message = "La hora de apertura es obligatoria")
        @JsonFormat(pattern = "HH:mm")
        LocalTime horaApertura,

        @Schema(example = "22:00", type = "string")
        @NotNull(message = "La hora de cierre es obligatoria")
        @JsonFormat(pattern = "HH:mm")
        LocalTime horaCierre,

        @Schema(example = "60", allowableValues = {"30", "60", "90", "120"})
        @NotNull(message = "La duracion del bloque es obligatoria")
        Integer duracionBloqueMinutos,

        @Schema(example = "Bloque A - planta baja")
        @Size(max = 120, message = "La ubicacion no puede superar 120 caracteres")
        String ubicacion) {
}
