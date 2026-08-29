package ec.edu.maestria.canchas.usuarios.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Devuelve 403 en formato JSON cuando la autorizacion falla en la cadena de
 * filtros.
 *
 * <p>Sin este manejador, Spring reenvia la peticion a {@code /error}, esa ruta
 * vuelve a pasar por la cadena de seguridad y el usuario recibe un 401
 * enganoso en lugar del 403 que corresponde.</p>
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Map.of(
                "marcaTiempo", LocalDateTime.now().toString(),
                "estado", 403,
                "error", "Acceso denegado",
                "mensaje", "Su rol no tiene permiso para ejecutar esta operacion",
                "ruta", request.getRequestURI()));
    }
}
