package ec.edu.maestria.canchas.canchas.dto;
import com.fasterxml.jackson.annotation.JsonFormat;
import ec.edu.maestria.canchas.canchas.domain.Cancha;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

@Schema(description = "Cancha del catalogo con su horario de atencion")
public record CanchaResponse(Long id,
                             String nombre,
                             String deporteCodigo,
                             String deporteNombre,
                             @JsonFormat(pattern = "HH:mm") LocalTime horaApertura,
                             @JsonFormat(pattern = "HH:mm") LocalTime horaCierre,
                             Integer duracionBloqueMinutos,
                             String ubicacion,
                             boolean activa) {

    public static CanchaResponse desde(Cancha cancha) {
        return new CanchaResponse(
                cancha.getId(),
                cancha.getNombre(),
                cancha.getDeporte().getCodigo(),
                cancha.getDeporte().getNombre(),
                cancha.getHoraApertura(),
                cancha.getHoraCierre(),
                cancha.getDuracionBloqueMinutos(),
                cancha.getUbicacion(),
                cancha.isActiva());
    }
}
