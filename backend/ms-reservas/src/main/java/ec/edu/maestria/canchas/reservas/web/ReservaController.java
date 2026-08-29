package ec.edu.maestria.canchas.reservas.web;

import ec.edu.maestria.canchas.reservas.dto.CancelarReservaRequest;
import ec.edu.maestria.canchas.reservas.dto.CrearReservaRequest;
import ec.edu.maestria.canchas.reservas.dto.ReservaResponse;
import ec.edu.maestria.canchas.reservas.dto.ResumenReservasResponse;
import ec.edu.maestria.canchas.reservas.security.UsuarioAutenticado;
import ec.edu.maestria.canchas.reservas.service.ReservaService;
import ec.edu.maestria.canchas.reservas.service.ResumenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ciclo de vida de las reservas.
 *
 * <p>La restriccion de RN-03 (cada usuario cancela solo lo suyo) se aplica en
 * el servicio y no con {@code @PreAuthorize}, porque depende del dueno de la
 * reserva concreta y no unicamente del rol.</p>
 */
@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas", description = "Creacion, consulta y cancelacion de reservas")
public class ReservaController {

    private final ReservaService reservaService;
    private final ResumenService resumenService;

    public ReservaController(ReservaService reservaService, ResumenService resumenService) {
        this.reservaService = reservaService;
        this.resumenService = resumenService;
    }

    @PostMapping
    @PreAuthorize("hasRole('USUARIO_FINAL')")
    @Operation(summary = "Crear una reserva (solo USUARIO_FINAL)",
            description = "Valida horario, mantenimiento, tope de reservas activas (RN-06) y "
                    + "solapamiento (RN-02) antes de confirmar.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reserva confirmada"),
            @ApiResponse(responseCode = "409", description = "Bloque ocupado o regla de negocio incumplida"),
            @ApiResponse(responseCode = "503", description = "ms-canchas no esta disponible")
    })
    public ResponseEntity<ReservaResponse> crear(@Valid @RequestBody CrearReservaRequest solicitud,
                                                 @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.crear(solicitud, usuario));
    }

    @GetMapping("/mias")
    @Operation(summary = "Historial de reservas del usuario autenticado")
    public List<ReservaResponse> misReservas(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return reservaService.misReservas(usuario);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una reserva por id",
            description = "El usuario final solo puede consultar sus propias reservas.")
    public ReservaResponse obtener(@PathVariable Long id,
                                   @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return reservaService.obtener(id, usuario);
    }

    @PostMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar una reserva",
            description = "RN-03: el usuario final cancela solo las suyas, el administrador cualquiera. "
                    + "RN-04: no se cancelan reservas cuyo horario ya comenzo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reserva cancelada; el bloque queda libre (RN-05)"),
            @ApiResponse(responseCode = "403", description = "La reserva pertenece a otro usuario"),
            @ApiResponse(responseCode = "409", description = "La reserva ya comenzo o no esta confirmada")
    })
    public ReservaResponse cancelar(@PathVariable Long id,
                                    @Valid @RequestBody(required = false) CancelarReservaRequest solicitud,
                                    @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return reservaService.cancelar(id, solicitud, usuario);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Listado global de reservas (solo ADMINISTRADOR)",
            description = "Sin parametros devuelve los ultimos 30 dias y los proximos 30.")
    public List<ReservaResponse> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long canchaId,
            @RequestParam(required = false) String estado,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        LocalDate inicio = desde != null ? desde : LocalDate.now().minusDays(30);
        LocalDate fin = hasta != null ? hasta : LocalDate.now().plusDays(30);
        return reservaService.listar(inicio, fin, canchaId, estado, usuario);
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Agregados de reservas para el modulo de reportes",
            description = "Endpoint de integracion que consume ms-reportes. Devuelve los totales por "
                    + "cancha y por dia sin exponer la base de datos de reservas.")
    public ResumenReservasResponse resumen(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return resumenService.resumen(desde, hasta);
    }
}
