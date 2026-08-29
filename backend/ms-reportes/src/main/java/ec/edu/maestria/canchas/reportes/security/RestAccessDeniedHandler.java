package ec.edu.maestria.canchas.reportes.security;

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
 * <p>En ms-reportes es imprescindible: la restriccion por rol se aplica en la
 * propia cadena de filtros ({@code hasRole("ADMINISTRADOR")}), no con
 * {@code @PreAuthorize}, de modo que sin este manejador un usuario final
 * autenticado recibiria 401 en lugar de 403.</p>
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
                "mensaje", "El modulo de reportes esta reservado al rol ADMINISTRADOR",
                "ruta", request.getRequestURI()));
    }
}
