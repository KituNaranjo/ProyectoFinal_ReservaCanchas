package ec.edu.maestria.canchas.reportes.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.util.List;

/** Agregados publicados por ms-reservas en {@code GET /api/reservas/resumen}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ResumenReservasDto(LocalDate desde,
                                 LocalDate hasta,
                                 long totalReservas,
                                 long totalCanceladas,
                                 long totalMinutosReservados,
                                 List<ResumenCanchaDto> porCancha,
                                 List<ResumenDiaDto> porDia) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResumenCanchaDto(Long canchaId,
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

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResumenDiaDto(LocalDate fecha, long reservas, long cancelaciones) {
    }
}
