package ec.edu.maestria.canchas.reportes.web;

import ec.edu.maestria.canchas.reportes.dto.ApiError;
import ec.edu.maestria.canchas.reportes.exception.ParametroInvalidoException;
import ec.edu.maestria.canchas.reportes.exception.ServicioNoDisponibleException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Traduce las excepciones a respuestas HTTP con formato {@link ApiError}. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({ParametroInvalidoException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> parametros(Exception ex, HttpServletRequest req) {
        return ResponseEntity.badRequest().body(ApiError.de(400, "Parametros invalidos",
                ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> accesoDenegado(AccessDeniedException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiError.de(403, "Acceso denegado",
                "El modulo de reportes esta reservado al rol ADMINISTRADOR", req.getRequestURI()));
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<ApiError> servicioCaido(ServicioNoDisponibleException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiError.de(503, "Servicio no disponible", ex.getMessage(), req.getRequestURI()));
    }

    /** Ruta inexistente: debe ser 404, no un 500 generico. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> rutaInexistente(NoResourceFoundException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError.de(404, "Ruta no encontrada",
                "La ruta solicitada no existe en este microservicio", req.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> inesperado(Exception ex, HttpServletRequest req) {
        log.error("Error inesperado en {}", req.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiError.de(500,
                "Error interno", "Ocurrio un error inesperado al generar el reporte", req.getRequestURI()));
    }
}
