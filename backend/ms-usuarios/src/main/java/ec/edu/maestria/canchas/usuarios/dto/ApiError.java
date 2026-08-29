package ec.edu.maestria.canchas.usuarios.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Formato unico de error de la API. Los cuatro microservicios lo replican para
 * que el frontend maneje los fallos de forma homogenea.
 */
@Schema(description = "Respuesta de error de la API")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(LocalDateTime marcaTiempo,
                       int estado,
                       String error,
                       String mensaje,
                       String ruta,
                       List<String> detalles) {

    public static ApiError de(int estado, String error, String mensaje, String ruta) {
        return new ApiError(LocalDateTime.now(), estado, error, mensaje, ruta, null);
    }

    public static ApiError de(int estado, String error, String mensaje, String ruta, List<String> detalles) {
        return new ApiError(LocalDateTime.now(), estado, error, mensaje, ruta, detalles);
    }
}
