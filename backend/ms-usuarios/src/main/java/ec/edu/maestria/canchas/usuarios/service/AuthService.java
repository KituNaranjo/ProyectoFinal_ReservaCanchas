package ec.edu.maestria.canchas.usuarios.service;

import ec.edu.maestria.canchas.usuarios.domain.Rol;
import ec.edu.maestria.canchas.usuarios.domain.Usuario;
import ec.edu.maestria.canchas.usuarios.dto.LoginRequest;
import ec.edu.maestria.canchas.usuarios.dto.RegistroRequest;
import ec.edu.maestria.canchas.usuarios.dto.TokenResponse;
import ec.edu.maestria.canchas.usuarios.dto.UsuarioResponse;
import ec.edu.maestria.canchas.usuarios.exception.CredencialesInvalidasException;
import ec.edu.maestria.canchas.usuarios.exception.ReglaNegocioException;
import ec.edu.maestria.canchas.usuarios.repository.RolRepository;
import ec.edu.maestria.canchas.usuarios.repository.UsuarioRepository;
import ec.edu.maestria.canchas.usuarios.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registro y autenticacion de usuarios.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository,
                       RolRepository rolRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Registra un usuario final. El rol ADMINISTRADOR nunca se asigna por esta
     * via: se otorga desde el seed o por un administrador ya existente.
     */
    @Transactional
    public TokenResponse registrar(RegistroRequest solicitud) {
        String email = solicitud.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ReglaNegocioException("Ya existe un usuario registrado con el email " + email);
        }
        Rol rolUsuarioFinal = rolRepository.findByCodigo(Rol.USUARIO_FINAL)
                .orElseThrow(() -> new IllegalStateException(
                        "El catalogo de roles no esta inicializado: falta " + Rol.USUARIO_FINAL));

        Usuario usuario = new Usuario();
        usuario.setNombre(solicitud.nombre().trim());
        usuario.setEmail(email);
        usuario.setPasswordHash(passwordEncoder.encode(solicitud.password()));
        usuario.setTelefono(textoONulo(solicitud.telefono()));
        usuario.setActivo(true);
        usuario.setRol(rolUsuarioFinal);
        usuarioRepository.save(usuario);

        log.info("Usuario registrado: {}", email);
        return emitirToken(usuario);
    }

    /**
     * Autentica al usuario. Un usuario inactivo no puede iniciar sesion, y el
     * mensaje de error no distingue entre email inexistente y contrasena
     * incorrecta para no filtrar que cuentas existen.
     */
    @Transactional(readOnly = true)
    public TokenResponse autenticar(LoginRequest solicitud) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(solicitud.email().trim())
                .orElseThrow(() -> new CredencialesInvalidasException("Email o contrasena incorrectos"));

        if (!passwordEncoder.matches(solicitud.password(), usuario.getPasswordHash())) {
            throw new CredencialesInvalidasException("Email o contrasena incorrectos");
        }
        if (!usuario.isActivo()) {
            throw new CredencialesInvalidasException(
                    "La cuenta se encuentra inactiva. Comuniquese con el administrador.");
        }
        return emitirToken(usuario);
    }

    private TokenResponse emitirToken(Usuario usuario) {
        return TokenResponse.de(
                jwtService.generarToken(usuario),
                jwtService.segundosDeVigencia(),
                UsuarioResponse.desde(usuario));
    }

    private static String textoONulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
