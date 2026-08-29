package ec.edu.maestria.canchas.reportes.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Reporte de ocupacion por cancha")
public record OcupacionResponse(LocalDate desde,
                                LocalDate hasta,
                                long diasDelPeriodo,
                                double horasReservadasTotales,
                                double horasDisponiblesTotales,
                                double porcentajeOcupacionGlobal,
                                List<OcupacionCancha> canchas) {
}
