package ec.edu.maestria.canchas.reportes.dto;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
@Schema(description = "Tablero de indicadores del modulo de reportes")
public record TableroResponse(LocalDate desde,
                              LocalDate hasta,
                              OcupacionResponse ocupacion,
                              ReservasPorPeriodoResponse reservasPorPeriodo,
                              CancelacionesResponse cancelaciones,
                              DemandaResponse demanda) {
}
