package ec.edu.maestria.canchas.reservas.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import ec.edu.maestria.canchas.reservas.domain.Reserva;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Reserva expuesta por la API.
 *
 * @param cancelable calculado por el servidor segun RN-03 y RN-04, para que el
 *                   frontend no tenga que reimplementar las reglas de negocio
 */
@Schema(description = "Reserva registrada en el sistema")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReservaResponse(Long id,
                              Long canchaId,
                              String canchaNombre,
                              String deporteCodigo,
                              Long usuarioId,
                              String usuarioEmail,
                              LocalDate fecha,
                              @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                              @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                              String estado,
                              LocalDateTime fechaCreacion,
                              LocalDateTime fechaCancelacion,
                              String canceladaPor,
                              String motivoCancelacion,
                              boolean cancelable) {

    public static ReservaResponse desde(Reserva reserva, boolean cancelable) {
        return new ReservaResponse(
                reserva.getId(),
                reserva.getCanchaId(),
                reserva.getCanchaNombre(),
                reserva.getDeporteCodigo(),
                reserva.getUsuarioId(),
                reserva.getUsuarioEmail(),
                reserva.getFecha(),
                reserva.getHoraInicio(),
                reserva.getHoraFin(),
                reserva.getEstado().getCodigo(),
                reserva.getFechaCreacion(),
                reserva.getFechaCancelacion(),
                reserva.getCanceladaPor(),
                reserva.getMotivoCancelacion(),
                cancelable);
    }
}
