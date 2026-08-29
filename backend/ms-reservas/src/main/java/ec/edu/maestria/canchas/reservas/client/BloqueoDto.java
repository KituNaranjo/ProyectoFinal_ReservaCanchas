package ec.edu.maestria.canchas.reservas.client;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.time.LocalTime;

/** Proyeccion local de un bloqueo de mantenimiento expuesto por ms-canchas. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BloqueoDto(Long id,
                         Long canchaId,
                         LocalDate fecha,
                         @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                         @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                         String motivo) {

    /** Indica si el bloque [inicio, fin) cae dentro de este bloqueo. */
    public boolean cubre(LocalTime inicio, LocalTime fin) {
        return inicio.isBefore(horaFin) && horaInicio.isBefore(fin);
    }
}
