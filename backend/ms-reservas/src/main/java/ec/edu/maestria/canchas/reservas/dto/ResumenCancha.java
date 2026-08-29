package ec.edu.maestria.canchas.reservas.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Agregado por cancha dentro de un rango de fechas.
 *
 * @param minutosReservados minutos efectivamente ocupados (reservas vigentes y
 *                          finalizadas); es el numerador del porcentaje de
 *                          ocupacion que calcula ms-reportes
 */
@Schema(description = "Totales de reservas de una cancha en el periodo consultado")
public record ResumenCancha(Long canchaId,
                            String canchaNombre,
                            String deporteCodigo,
                            long reservasVigentes,
                            long reservasFinalizadas,
                            long reservasCanceladas,
                            long minutosReservados) {

    public long reservasEfectivas() {
        return reservasVigentes + reservasFinalizadas;
    }
}
