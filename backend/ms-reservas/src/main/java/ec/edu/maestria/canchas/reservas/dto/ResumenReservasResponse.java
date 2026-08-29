package ec.edu.maestria.canchas.reservas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Agregados de reservas para el modulo de reportes")
public record ResumenReservasResponse(LocalDate desde,
                                      LocalDate hasta,
                                      long totalReservas,
                                      long totalCanceladas,
                                      long totalMinutosReservados,
                                      List<ResumenCancha> porCancha,
                                      List<ResumenDia> porDia) {
}
