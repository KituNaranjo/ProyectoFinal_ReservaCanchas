package ec.edu.maestria.canchas.reservas.client;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CanchaDto(Long id,
                        String nombre,
                        String deporteCodigo,
                        String deporteNombre,
                        @JsonFormat(pattern = "HH:mm") LocalTime horaApertura,
                        @JsonFormat(pattern = "HH:mm") LocalTime horaCierre,
                        Integer duracionBloqueMinutos,
                        String ubicacion,
                        boolean activa) {
}
