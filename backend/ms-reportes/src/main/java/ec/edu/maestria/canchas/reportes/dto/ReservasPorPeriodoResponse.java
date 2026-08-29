package ec.edu.maestria.canchas.reportes.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** Numero de reservas por dia y por deporte dentro del periodo. */
@Schema(description = "Reporte de reservas por periodo")
public record ReservasPorPeriodoResponse(LocalDate desde,
                                         LocalDate hasta,
                                         long totalReservas,
                                         List<PuntoSerie> porDia,
                                         List<PuntoCategoria> porDeporte,
                                         List<PuntoCategoria> porCancha) {

    @Schema(description = "Valor de la serie temporal")
    public record PuntoSerie(LocalDate fecha, long reservas, long cancelaciones) {
    }

    @Schema(description = "Total agrupado por una categoria")
    public record PuntoCategoria(String etiqueta, long reservas) {
    }
}
