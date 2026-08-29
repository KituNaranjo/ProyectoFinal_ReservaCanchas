package ec.edu.maestria.canchas.reportes.dto;
import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Ocupacion de una cancha en el periodo")
public record OcupacionCancha(Long canchaId,
                              String canchaNombre,
                              String deporteCodigo,
                              boolean activa,
                              long reservas,
                              double horasReservadas,
                              double horasDisponibles,
                              double porcentajeOcupacion) {
}
