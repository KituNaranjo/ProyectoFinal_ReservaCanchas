package ec.edu.maestria.canchas.reservas.web;

import ec.edu.maestria.canchas.reservas.dto.DisponibilidadResponse;
import ec.edu.maestria.canchas.reservas.security.UsuarioAutenticado;
import ec.edu.maestria.canchas.reservas.service.DisponibilidadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta de disponibilidad. Disponible para cualquier usuario autenticado,
 * tal como define la matriz de permisos del alcance funcional.
 */
@RestController
@RequestMapping("/api/disponibilidad")
@Tag(name = "Disponibilidad", description = "Grilla de bloques horarios por cancha y fecha")
public class DisponibilidadController {

    private final DisponibilidadService disponibilidadService;

    public DisponibilidadController(DisponibilidadService disponibilidadService) {
        this.disponibilidadService = disponibilidadService;
    }

    @GetMapping
    @Operation(summary = "Consultar la disponibilidad de una cancha en una fecha",
            description = "Devuelve todos los bloques del horario de atencion con su estado: "
                    + "DISPONIBLE, OCUPADO, BLOQUEADO (mantenimiento) o NO_DISPONIBLE (ya transcurrido).")
    public DisponibilidadResponse consultar(
            @RequestParam Long canchaId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return disponibilidadService.consultar(canchaId, fecha, usuario);
    }
}
