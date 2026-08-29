package ec.edu.maestria.canchas.reservas.client;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.time.LocalTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BloqueoDto(Long id,
                         Long canchaId,
                         LocalDate fecha,
                         @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                         @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                         String motivo) {

    public boolean cubre(LocalTime inicio, LocalTime fin) {
        return inicio.isBefore(horaFin) && horaInicio.isBefore(fin);
    }
}
