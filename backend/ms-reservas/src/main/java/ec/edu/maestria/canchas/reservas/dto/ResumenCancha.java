package ec.edu.maestria.canchas.reservas.dto;

import io.swagger.v3.oas.annotations.media.Schema;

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
