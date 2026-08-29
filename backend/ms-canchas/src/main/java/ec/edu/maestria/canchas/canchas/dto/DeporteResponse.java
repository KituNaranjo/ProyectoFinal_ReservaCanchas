package ec.edu.maestria.canchas.canchas.dto;
import ec.edu.maestria.canchas.canchas.domain.Deporte;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Deporte del catalogo")
public record DeporteResponse(Long id, String codigo, String nombre) {

    public static DeporteResponse desde(Deporte deporte) {
        return new DeporteResponse(deporte.getId(), deporte.getCodigo(), deporte.getNombre());
    }
}
