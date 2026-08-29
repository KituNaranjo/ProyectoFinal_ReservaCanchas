package ec.edu.maestria.canchas.reportes.client;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalTime;

/** Proyeccion local de la cancha expuesta por ms-canchas. */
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

    /**
     * Minutos reservables por dia: solo se cuentan los bloques completos que
     * caben en el horario de atencion, que es exactamente lo que ms-reservas
     * ofrece en la grilla. Usar la ventana bruta inflaria el denominador del
     * porcentaje de ocupacion.
     */
    public long minutosReservablesPorDia() {
        if (duracionBloqueMinutos == null || duracionBloqueMinutos <= 0) {
            return 0;
        }
        long ventana = (horaCierre.getHour() * 60L + horaCierre.getMinute())
                - (horaApertura.getHour() * 60L + horaApertura.getMinute());
        return (ventana / duracionBloqueMinutos) * duracionBloqueMinutos;
    }
}
