package ec.edu.maestria.canchas.reportes.client;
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

    public long minutosReservablesPorDia() {
        if (duracionBloqueMinutos == null || duracionBloqueMinutos <= 0) {
            return 0;
        }
        long ventana = (horaCierre.getHour() * 60L + horaCierre.getMinute())
                - (horaApertura.getHour() * 60L + horaApertura.getMinute());
        return (ventana / duracionBloqueMinutos) * duracionBloqueMinutos;
    }
}
