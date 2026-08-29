package ec.edu.maestria.canchas.reportes.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * Vista compuesta para el microfrontend de reportes.
 *
 * <p>Reune los cuatro reportes en una sola respuesta para que mf-reportes pinte
 * el tablero con una unica llamada.</p>
 */
@Schema(description = "Tablero de indicadores del modulo de reportes")
public record TableroResponse(LocalDate desde,
                              LocalDate hasta,
                              OcupacionResponse ocupacion,
                              ReservasPorPeriodoResponse reservasPorPeriodo,
                              CancelacionesResponse cancelaciones,
                              DemandaResponse demanda) {
}
