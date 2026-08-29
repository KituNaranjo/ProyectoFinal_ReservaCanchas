package ec.edu.maestria.canchas.canchas.web;
import ec.edu.maestria.canchas.canchas.dto.BloqueoRequest;
import ec.edu.maestria.canchas.canchas.dto.BloqueoResponse;
import ec.edu.maestria.canchas.canchas.dto.CambiarEstadoRequest;
import ec.edu.maestria.canchas.canchas.dto.CanchaRequest;
import ec.edu.maestria.canchas.canchas.dto.CanchaResponse;
import ec.edu.maestria.canchas.canchas.service.BloqueoService;
import ec.edu.maestria.canchas.canchas.service.CanchaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/canchas")
@Tag(name = "Canchas", description = "Catalogo de canchas, horarios y bloqueos de mantenimiento")
public class CanchaController {
    private final CanchaService canchaService;
    private final BloqueoService bloqueoService;
    public CanchaController(CanchaService canchaService, BloqueoService bloqueoService) {
        this.canchaService = canchaService;
        this.bloqueoService = bloqueoService;
    }

    @GetMapping
    @Operation(summary = "Listar canchas",
            description = "Filtros opcionales por deporte (PADEL, TENIS, BASQUET) y por estado.")
    public List<CanchaResponse> listar(@RequestParam(required = false) String deporte,
                                       @RequestParam(required = false) Boolean activa) {
        return canchaService.listar(deporte, activa);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una cancha por id",
            description = "Lo consume ms-reservas para conocer el horario de atencion de la cancha.")
    public CanchaResponse obtener(@PathVariable Long id) {
        return canchaService.obtener(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crear una cancha (solo ADMINISTRADOR)")
    public ResponseEntity<CanchaResponse> crear(@Valid @RequestBody CanchaRequest solicitud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(canchaService.crear(solicitud));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Editar una cancha (solo ADMINISTRADOR)")
    public CanchaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CanchaRequest solicitud) {
        return canchaService.actualizar(id, solicitud);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Activar o inactivar una cancha (solo ADMINISTRADOR)",
            description = "Las canchas no se eliminan: se inactivan, para preservar el historico de reservas.")
    public CanchaResponse cambiarEstado(@PathVariable Long id,
                                        @Valid @RequestBody CambiarEstadoRequest solicitud) {
        return canchaService.cambiarEstado(id, solicitud.activa());
    }

    @GetMapping("/{id}/bloqueos")
    @Operation(summary = "Listar bloqueos de mantenimiento de una cancha",
            description = "Sin parametro fecha devuelve los bloqueos de hoy en adelante.")
    public List<BloqueoResponse> listarBloqueos(
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return bloqueoService.listar(id, fecha);
    }

    @PostMapping("/{id}/bloqueos")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Registrar un bloqueo de mantenimiento (solo ADMINISTRADOR)")
    public ResponseEntity<BloqueoResponse> crearBloqueo(@PathVariable Long id,
                                                        @Valid @RequestBody BloqueoRequest solicitud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bloqueoService.crear(id, solicitud));
    }

    @DeleteMapping("/bloqueos/{bloqueoId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Eliminar un bloqueo de mantenimiento (solo ADMINISTRADOR)")
    public ResponseEntity<Void> eliminarBloqueo(@PathVariable Long bloqueoId) {
        bloqueoService.eliminar(bloqueoId);
        return ResponseEntity.noContent().build();
    }
}
