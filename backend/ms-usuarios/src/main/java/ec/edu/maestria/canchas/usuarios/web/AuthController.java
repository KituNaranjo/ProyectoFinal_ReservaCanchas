package ec.edu.maestria.canchas.usuarios.web;

import ec.edu.maestria.canchas.usuarios.dto.ApiError;
import ec.edu.maestria.canchas.usuarios.dto.LoginRequest;
import ec.edu.maestria.canchas.usuarios.dto.RegistroRequest;
import ec.edu.maestria.canchas.usuarios.dto.TokenResponse;
import ec.edu.maestria.canchas.usuarios.dto.UsuarioResponse;
import ec.edu.maestria.canchas.usuarios.security.UsuarioAutenticado;
import ec.edu.maestria.canchas.usuarios.service.AuthService;
import ec.edu.maestria.canchas.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de registro, login y consulta de la sesion vigente.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticacion", description = "Registro, inicio de sesion y sesion vigente")
public class AuthController {

    private final AuthService authService;
    private final UsuarioService usuarioService;

    public AuthController(AuthService authService, UsuarioService usuarioService) {
        this.authService = authService;
        this.usuarioService = usuarioService;
    }

    @PostMapping("/registro")
    @SecurityRequirements
    @Operation(summary = "Registrar un nuevo usuario final",
            description = "Crea la cuenta con rol USUARIO_FINAL y devuelve directamente el token de acceso.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado"),
            @ApiResponse(responseCode = "409", description = "El email ya esta registrado",
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<TokenResponse> registrar(@Valid @RequestBody RegistroRequest solicitud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(solicitud));
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Iniciar sesion",
            description = "Devuelve un token JWT valido para todos los microservicios del sistema.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticacion correcta"),
            @ApiResponse(responseCode = "401", description = "Credenciales invalidas o cuenta inactiva")
    })
    public TokenResponse login(@Valid @RequestBody LoginRequest solicitud) {
        return authService.autenticar(solicitud);
    }

    @GetMapping("/me")
    @Operation(summary = "Datos del usuario de la sesion vigente")
    public UsuarioResponse sesionVigente(@AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return usuarioService.obtenerPorEmail(autenticado.email());
    }
}
