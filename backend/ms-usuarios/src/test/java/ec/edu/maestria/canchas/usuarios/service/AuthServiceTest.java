package ec.edu.maestria.canchas.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.maestria.canchas.usuarios.domain.Rol;
import ec.edu.maestria.canchas.usuarios.domain.Usuario;
import ec.edu.maestria.canchas.usuarios.dto.LoginRequest;
import ec.edu.maestria.canchas.usuarios.dto.RegistroRequest;
import ec.edu.maestria.canchas.usuarios.dto.TokenResponse;
import ec.edu.maestria.canchas.usuarios.exception.CredencialesInvalidasException;
import ec.edu.maestria.canchas.usuarios.exception.ReglaNegocioException;
import ec.edu.maestria.canchas.usuarios.repository.RolRepository;
import ec.edu.maestria.canchas.usuarios.repository.UsuarioRepository;
import ec.edu.maestria.canchas.usuarios.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Registro y autenticacion.
 *
 * <p>Aqui se comprueban dos cosas que importan mas que el camino feliz: que
 * la contrasena nunca se guarde en claro y que un usuario inactivo no pueda
 * entrar.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private RolRepository rolRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;

    private AuthService servicio;

    private static final Rol USUARIO_FINAL = rol(2L, Rol.USUARIO_FINAL);
    private static final Rol ADMINISTRADOR = rol(1L, Rol.ADMINISTRADOR);

    private static Rol rol(long id, String codigo) {
        Rol rol = new Rol();
        rol.setId(id);
        rol.setCodigo(codigo);
        rol.setDescripcion(codigo);
        return rol;
    }

    private static Usuario usuario(String email, String hash, boolean activo, Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setId(2L);
        usuario.setNombre("Carlos Vera");
        usuario.setEmail(email);
        usuario.setPasswordHash(hash);
        usuario.setActivo(activo);
        usuario.setRol(rol);
        return usuario;
    }

    @BeforeEach
    void prepararServicio() {
        servicio = new AuthService(usuarioRepository, rolRepository, passwordEncoder, jwtService);
        lenient().when(jwtService.generarToken(any())).thenReturn("token-de-prueba");
        lenient().when(jwtService.segundosDeVigencia()).thenReturn(28800L);
    }

    // =====================================================================
    @Nested
    @DisplayName("registro")
    class Registro {

        private RegistroRequest solicitud(String email) {
            return new RegistroRequest("Carlos Vera", email, "User123!", "0999000002");
        }

        @Test
        @DisplayName("registra al usuario con rol USUARIO_FINAL y devuelve el token")
        void registroCorrecto() {
            when(usuarioRepository.existsByEmailIgnoreCase("carlos@mail.com")).thenReturn(false);
            when(rolRepository.findByCodigo(Rol.USUARIO_FINAL)).thenReturn(Optional.of(USUARIO_FINAL));
            when(passwordEncoder.encode("User123!")).thenReturn("$2a$10$hash");

            TokenResponse respuesta = servicio.registrar(solicitud("carlos@mail.com"));

            assertThat(respuesta.token()).isEqualTo("token-de-prueba");
            assertThat(respuesta.tipo()).isEqualTo("Bearer");
            assertThat(respuesta.expiraEnSegundos()).isEqualTo(28800L);
            assertThat(respuesta.usuario().rol()).isEqualTo(Rol.USUARIO_FINAL);
            assertThat(respuesta.usuario().activo()).isTrue();
        }

        @Test
        @DisplayName("nunca persiste la contrasena en claro")
        void guardaSoloElHash() {
            when(usuarioRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
            when(rolRepository.findByCodigo(Rol.USUARIO_FINAL)).thenReturn(Optional.of(USUARIO_FINAL));
            when(passwordEncoder.encode("User123!")).thenReturn("$2a$10$hash");

            servicio.registrar(solicitud("carlos@mail.com"));

            ArgumentCaptor<Usuario> capturado = ArgumentCaptor.forClass(Usuario.class);
            verify(usuarioRepository).save(capturado.capture());
            assertThat(capturado.getValue().getPasswordHash())
                    .isEqualTo("$2a$10$hash")
                    .isNotEqualTo("User123!");
            verify(passwordEncoder).encode("User123!");
        }

        @Test
        @DisplayName("normaliza el email a minusculas y sin espacios")
        void normalizaElEmail() {
            when(usuarioRepository.existsByEmailIgnoreCase("carlos@mail.com")).thenReturn(false);
            when(rolRepository.findByCodigo(Rol.USUARIO_FINAL)).thenReturn(Optional.of(USUARIO_FINAL));
            when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hash");

            TokenResponse respuesta = servicio.registrar(solicitud("  CarLos@Mail.COM  "));

            assertThat(respuesta.usuario().email()).isEqualTo("carlos@mail.com");
        }

        @Test
        @DisplayName("rechaza un email ya registrado")
        void emailDuplicado() {
            when(usuarioRepository.existsByEmailIgnoreCase("carlos@mail.com")).thenReturn(true);

            assertThatThrownBy(() -> servicio.registrar(solicitud("carlos@mail.com")))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("Ya existe un usuario registrado");
            verify(usuarioRepository, never()).save(any());
        }

        @Test
        @DisplayName("el registro publico nunca otorga el rol ADMINISTRADOR")
        void nuncaCreaAdministradores() {
            when(usuarioRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
            when(rolRepository.findByCodigo(Rol.USUARIO_FINAL)).thenReturn(Optional.of(USUARIO_FINAL));
            when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hash");

            servicio.registrar(solicitud("nuevo@mail.com"));

            verify(rolRepository).findByCodigo(Rol.USUARIO_FINAL);
            verify(rolRepository, never()).findByCodigo(Rol.ADMINISTRADOR);
        }

        @Test
        @DisplayName("un telefono en blanco se guarda como nulo")
        void telefonoVacio() {
            when(usuarioRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
            when(rolRepository.findByCodigo(Rol.USUARIO_FINAL)).thenReturn(Optional.of(USUARIO_FINAL));
            when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hash");

            TokenResponse respuesta = servicio.registrar(
                    new RegistroRequest("Carlos Vera", "nuevo@mail.com", "User123!", "   "));

            assertThat(respuesta.usuario().telefono()).isNull();
        }

        @Test
        @DisplayName("si falta el catalogo de roles, el fallo es explicito")
        void catalogoDeRolesVacio() {
            when(usuarioRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
            when(rolRepository.findByCodigo(Rol.USUARIO_FINAL)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.registrar(solicitud("nuevo@mail.com")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("catalogo de roles");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("inicio de sesion")
    class Login {

        @Test
        @DisplayName("autentica con las credenciales correctas")
        void loginCorrecto() {
            Usuario carlos = usuario("carlos@mail.com", "$2a$10$hash", true, USUARIO_FINAL);
            when(usuarioRepository.findByEmailIgnoreCase("carlos@mail.com"))
                    .thenReturn(Optional.of(carlos));
            when(passwordEncoder.matches("User123!", "$2a$10$hash")).thenReturn(true);

            TokenResponse respuesta = servicio.autenticar(
                    new LoginRequest("carlos@mail.com", "User123!"));

            assertThat(respuesta.token()).isEqualTo("token-de-prueba");
            assertThat(respuesta.usuario().email()).isEqualTo("carlos@mail.com");
        }

        @Test
        @DisplayName("un email inexistente y una contrasena incorrecta dan el MISMO mensaje")
        void mensajeIndistinguible() {
            // No debe revelarse que cuentas existen.
            when(usuarioRepository.findByEmailIgnoreCase("fantasma@mail.com"))
                    .thenReturn(Optional.empty());

            Usuario carlos = usuario("carlos@mail.com", "$2a$10$hash", true, USUARIO_FINAL);
            when(usuarioRepository.findByEmailIgnoreCase("carlos@mail.com"))
                    .thenReturn(Optional.of(carlos));
            when(passwordEncoder.matches("incorrecta", "$2a$10$hash")).thenReturn(false);

            Throwable inexistente = org.assertj.core.api.Assertions.catchThrowable(() ->
                    servicio.autenticar(new LoginRequest("fantasma@mail.com", "User123!")));
            Throwable claveMala = org.assertj.core.api.Assertions.catchThrowable(() ->
                    servicio.autenticar(new LoginRequest("carlos@mail.com", "incorrecta")));

            assertThat(inexistente).isInstanceOf(CredencialesInvalidasException.class);
            assertThat(claveMala).isInstanceOf(CredencialesInvalidasException.class);
            assertThat(inexistente.getMessage()).isEqualTo(claveMala.getMessage());
        }

        @Test
        @DisplayName("un usuario inactivo no puede entrar aunque la contrasena sea correcta")
        void usuarioInactivo() {
            Usuario ana = usuario("ana@mail.com", "$2a$10$hash", false, USUARIO_FINAL);
            when(usuarioRepository.findByEmailIgnoreCase("ana@mail.com")).thenReturn(Optional.of(ana));
            when(passwordEncoder.matches("User123!", "$2a$10$hash")).thenReturn(true);

            assertThatThrownBy(() -> servicio.autenticar(new LoginRequest("ana@mail.com", "User123!")))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessageContaining("inactiva");
        }

        @Test
        @DisplayName("no se emite token cuando la autenticacion falla")
        void sinTokenSiFalla() {
            when(usuarioRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.autenticar(new LoginRequest("x@mail.com", "y")))
                    .isInstanceOf(CredencialesInvalidasException.class);
            verify(jwtService, never()).generarToken(any());
        }

        @Test
        @DisplayName("el administrador se autentica con su propio rol")
        void loginDeAdministrador() {
            Usuario admin = usuario("admin@canchas.com", "$2a$10$hash", true, ADMINISTRADOR);
            when(usuarioRepository.findByEmailIgnoreCase("admin@canchas.com"))
                    .thenReturn(Optional.of(admin));
            when(passwordEncoder.matches("Admin123!", "$2a$10$hash")).thenReturn(true);

            TokenResponse respuesta = servicio.autenticar(
                    new LoginRequest("admin@canchas.com", "Admin123!"));

            assertThat(respuesta.usuario().rol()).isEqualTo(Rol.ADMINISTRADOR);
        }
    }
}
