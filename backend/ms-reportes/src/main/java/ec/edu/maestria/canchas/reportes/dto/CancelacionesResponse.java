package ec.edu.maestria.canchas.reportes.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/**
 * Cancelaciones del periodo.
 *
 * @param tasaCancelacion porcentaje de cancelaciones sobre el total de reservas
 *                        registradas (efectivas mas canceladas)
 */
@Schema(description = "Reporte de cancelaciones")
public record CancelacionesResponse(LocalDate desde,
                                    LocalDate hasta,
                                    long totalCancelaciones,
                                    long totalReservasRegistradas,
                                    double tasaCancelacion,
                                    List<DetalleCancelacion> porCancha,
                                    List<PuntoDia> porDia) {

    @Schema(description = "Cancelaciones de una cancha")
    public record DetalleCancelacion(Long canchaId,
                                     String canchaNombre,
                                     String deporteCodigo,
                                     long cancelaciones) {
    }

    @Schema(description = "Cancelaciones de un dia")
    public record PuntoDia(LocalDate fecha, long cancelaciones) {
    }
}
