package ec.edu.maestria.canchas.reservas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/**
 * Resumen agregado que consume ms-reportes.
 *
 * <p>Se expone un unico endpoint agregado en lugar de dejar que ms-reportes
 * lea la base de reservas: mantiene la independencia de datos entre
 * microservicios y evita traer miles de filas por la red.</p>
 */
@Schema(description = "Agregados de reservas para el modulo de reportes")
public record ResumenReservasResponse(LocalDate desde,
                                      LocalDate hasta,
                                      long totalReservas,
                                      long totalCanceladas,
                                      long totalMinutosReservados,
                                      List<ResumenCancha> porCancha,
                                      List<ResumenDia> porDia) {
}
