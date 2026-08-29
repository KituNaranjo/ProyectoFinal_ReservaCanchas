package ec.edu.maestria.canchas.reportes.dto;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
@Schema(description = "Reporte de canchas con mayor y menor demanda")
public record DemandaResponse(LocalDate desde,
                              LocalDate hasta,
                              List<OcupacionCancha> mayorDemanda,
                              List<OcupacionCancha> menorDemanda) {
}
