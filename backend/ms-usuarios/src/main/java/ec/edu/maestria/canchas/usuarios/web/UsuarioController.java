package ec.edu.maestria.canchas.usuarios.web;

import ec.edu.maestria.canchas.usuarios.dto.CambiarEstadoRequest;
import ec.edu.maestria.canchas.usuarios.dto.UsuarioResponse;
import ec.edu.maestria.canchas.usuarios.security.UsuarioAutenticado;
import ec.edu.maestria.canchas.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gestion del padron de usuarios. Reservado al rol ADMINISTRADOR.
 */
@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Administracion de usuarios (solo ADMINISTRADOR)")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    @Operation(summary = "Listar todos los usuarios")
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un usuario por id")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return usuarioService.obtener(id);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Activar o inactivar un usuario")
    public UsuarioResponse cambiarEstado(@PathVariable Long id,
                                         @Valid @RequestBody CambiarEstadoRequest solicitud,
                                         @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return usuarioService.cambiarEstado(id, solicitud.activo(), autenticado.id());
    }
}
