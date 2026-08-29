package ec.edu.maestria.canchas.reservas.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

/**
 * Bloque horario de la grilla de disponibilidad.
 *
 * @param reservaId identificador de la reserva que ocupa el bloque, presente
 *                  solo cuando quien consulta es su dueno o un administrador
 * @param esMia     permite al frontend ofrecer directamente la cancelacion
 */
@Schema(description = "Bloque horario de la grilla de disponibilidad")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record BloqueHorarioResponse(@JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                                    @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                                    EstadoBloque estado,
                                    String detalle,
                                    Long reservaId,
                                    Boolean esMia) {

    public static BloqueHorarioResponse libre(LocalTime inicio, LocalTime fin) {
        return new BloqueHorarioResponse(inicio, fin, EstadoBloque.DISPONIBLE, null, null, null);
    }

    public static BloqueHorarioResponse de(LocalTime inicio, LocalTime fin,
                                           EstadoBloque estado, String detalle) {
        return new BloqueHorarioResponse(inicio, fin, estado, detalle, null, null);
    }

    public static BloqueHorarioResponse ocupado(LocalTime inicio, LocalTime fin,
                                                String detalle, Long reservaId, boolean esMia) {
        return new BloqueHorarioResponse(inicio, fin, EstadoBloque.OCUPADO, detalle, reservaId, esMia);
    }
}
