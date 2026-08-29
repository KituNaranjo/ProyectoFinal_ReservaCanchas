package ec.edu.maestria.canchas.canchas.dto;
import com.fasterxml.jackson.annotation.JsonFormat;
import ec.edu.maestria.canchas.canchas.domain.BloqueoMantenimiento;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;

@Schema(description = "Bloqueo de mantenimiento registrado")
public record BloqueoResponse(Long id,
                              Long canchaId,
                              LocalDate fecha,
                              @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                              @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                              String motivo) {

    public static BloqueoResponse desde(BloqueoMantenimiento bloqueo) {
        return new BloqueoResponse(
                bloqueo.getId(),
                bloqueo.getCancha().getId(),
                bloqueo.getFecha(),
                bloqueo.getHoraInicio(),
                bloqueo.getHoraFin(),
                bloqueo.getMotivo());
    }
}
