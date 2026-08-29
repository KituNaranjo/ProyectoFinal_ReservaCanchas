package ec.edu.maestria.canchas.reservas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(description = "Totales de reservas de un dia")
public record ResumenDia(LocalDate fecha, long reservas, long cancelaciones) {
}
