package ec.edu.maestria.canchas.reservas.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Grilla de disponibilidad de una cancha en una fecha (RN-01). */
@Schema(description = "Disponibilidad de una cancha en una fecha concreta")
public record DisponibilidadResponse(Long canchaId,
                                     String canchaNombre,
                                     String deporteCodigo,
                                     String deporteNombre,
                                     LocalDate fecha,
                                     @JsonFormat(pattern = "HH:mm") LocalTime horaApertura,
                                     @JsonFormat(pattern = "HH:mm") LocalTime horaCierre,
                                     Integer duracionBloqueMinutos,
                                     long bloquesDisponibles,
                                     List<BloqueHorarioResponse> bloques) {
}
