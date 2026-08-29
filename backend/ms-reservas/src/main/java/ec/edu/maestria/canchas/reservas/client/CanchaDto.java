package ec.edu.maestria.canchas.reservas.client;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalTime;

/**
 * Proyeccion local de la cancha expuesta por ms-canchas.
 *
 * <p>Es una copia deliberada del contrato remoto, no una dependencia compilada
 * contra el otro microservicio: asi ms-reservas puede evolucionar sin acoplarse
 * a las clases internas de ms-canchas.</p>
 */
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
