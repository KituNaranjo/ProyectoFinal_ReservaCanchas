package ec.edu.maestria.canchas.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import ec.edu.maestria.canchas.usuarios.domain.Rol;
import ec.edu.maestria.canchas.usuarios.domain.Usuario;
import ec.edu.maestria.canchas.usuarios.exception.RecursoNoEncontradoException;
import ec.edu.maestria.canchas.usuarios.exception.ReglaNegocioException;
import ec.edu.maestria.canchas.usuarios.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Administracion del padron de usuarios.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UsuarioService")
class UsuarioServiceTest {

    private static final long ID_ADMIN = 1L;
    private static final long ID_CARLOS = 2L;

    @Mock private UsuarioRepository usuarioRepository;

    private UsuarioService servicio;

    private static Usuario usuario(long id, String email, boolean activo, String rolCodigo) {
        Rol rol = new Rol();
        rol.setId(1L);
        rol.setCodigo(rolCodigo);
        rol.setDescripcion(rolCodigo);

        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNombre("Usuario " + id);
        usuario.setEmail(email);
        usuario.setPasswordHash("$2a$10$hash");
        usuario.setActivo(activo);
        usuario.setRol(rol);
        return usuario;
    }

    @BeforeEach
    void prepararServicio() {
        servicio = new UsuarioService(usuarioRepository);
    }

    @Test
    @DisplayName("inactivar a otro usuario cambia su estado")
    void inactivaAOtro() {
        Usuario carlos = usuario(ID_CARLOS, "carlos@mail.com", true, Rol.USUARIO_FINAL);
        when(usuarioRepository.findById(ID_CARLOS)).thenReturn(Optional.of(carlos));

        assertThat(servicio.cambiarEstado(ID_CARLOS, false, ID_ADMIN).activo()).isFalse();
        assertThat(carlos.isActivo()).isFalse();
    }

    @Test
    @DisplayName("un administrador no puede inactivar su propia cuenta")
    void noSeAutoInactiva() {
        Usuario admin = usuario(ID_ADMIN, "admin@canchas.com", true, Rol.ADMINISTRADOR);
        when(usuarioRepository.findById(ID_ADMIN)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> servicio.cambiarEstado(ID_ADMIN, false, ID_ADMIN))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("su propia cuenta");
        assertThat(admin.isActivo()).isTrue();
    }

    @Test
    @DisplayName("un administrador si puede reactivar su propia cuenta")
    void siPuedeAutoActivarse() {
        Usuario admin = usuario(ID_ADMIN, "admin@canchas.com", false, Rol.ADMINISTRADOR);
        when(usuarioRepository.findById(ID_ADMIN)).thenReturn(Optional.of(admin));

        assertThat(servicio.cambiarEstado(ID_ADMIN, true, ID_ADMIN).activo()).isTrue();
    }

    @Test
    @DisplayName("la respuesta nunca expone el hash de la contrasena")
    void noExponeElHash() {
        Usuario carlos = usuario(ID_CARLOS, "carlos@mail.com", true, Rol.USUARIO_FINAL);
        when(usuarioRepository.findById(ID_CARLOS)).thenReturn(Optional.of(carlos));

        assertThat(servicio.obtener(ID_CARLOS).toString()).doesNotContain("$2a$10$hash");
    }

    @Test
    @DisplayName("un usuario inexistente devuelve recurso no encontrado")
    void usuarioInexistente() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtener(99L))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("buscar por un email inexistente devuelve recurso no encontrado")
    void emailInexistente() {
        when(usuarioRepository.findByEmailIgnoreCase("fantasma@mail.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtenerPorEmail("fantasma@mail.com"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
