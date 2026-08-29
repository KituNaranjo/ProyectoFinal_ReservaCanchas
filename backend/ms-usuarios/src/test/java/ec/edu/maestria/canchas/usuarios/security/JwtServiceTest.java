package ec.edu.maestria.canchas.usuarios.security;

import static org.assertj.core.api.Assertions.assertThat;

import ec.edu.maestria.canchas.usuarios.config.JwtProperties;
import ec.edu.maestria.canchas.usuarios.domain.Rol;
import ec.edu.maestria.canchas.usuarios.domain.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Emision y verificacion del token.
 *
 * <p>Es la pieza de la que depende la seguridad de los cuatro
 * microservicios: si un token manipulado o firmado con otra clave se
 * aceptara, cualquiera podria suplantar a un administrador.</p>
 */
@DisplayName("JwtService")
class JwtServiceTest {

    private static final String CLAVE =
            "clave-secreta-de-desarrollo-proyecto-canchas-2026-min-32-bytes";
    private static final String OTRA_CLAVE =
            "otra-clave-completamente-distinta-de-al-menos-32-bytes-para-hs256";

    private final JwtService servicio = new JwtService(new JwtProperties(CLAVE, 480, "ms-usuarios"));

    private static Usuario usuario(long id, String email, String nombre, String rolCodigo) {
        Rol rol = new Rol();
        rol.setId(1L);
        rol.setCodigo(rolCodigo);
        rol.setDescripcion(rolCodigo);

        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPasswordHash("no-relevante");
        usuario.setActivo(true);
        usuario.setRol(rol);
        return usuario;
    }

    @Test
    @DisplayName("el token emitido se verifica y conserva la identidad completa")
    void ciclocompleto() {
        Usuario admin = usuario(1L, "admin@canchas.com", "Administrador", Rol.ADMINISTRADOR);

        UsuarioAutenticado verificado = servicio.verificar(servicio.generarToken(admin));

        assertThat(verificado).isNotNull();
        assertThat(verificado.id()).isEqualTo(1L);
        assertThat(verificado.email()).isEqualTo("admin@canchas.com");
        assertThat(verificado.nombre()).isEqualTo("Administrador");
        assertThat(verificado.rol()).isEqualTo(Rol.ADMINISTRADOR);
        assertThat(verificado.esAdministrador()).isTrue();
    }

    @Test
    @DisplayName("el rol viaja en el token: un usuario final no queda marcado como administrador")
    void conservaElRol() {
        Usuario carlos = usuario(2L, "carlos@mail.com", "Carlos Vera", Rol.USUARIO_FINAL);

        UsuarioAutenticado verificado = servicio.verificar(servicio.generarToken(carlos));

        assertThat(verificado.rol()).isEqualTo(Rol.USUARIO_FINAL);
        assertThat(verificado.esAdministrador()).isFalse();
    }

    @Test
    @DisplayName("un token firmado con otra clave se rechaza")
    void firmaConClaveDistinta() {
        JwtService impostor = new JwtService(new JwtProperties(OTRA_CLAVE, 480, "ms-usuarios"));
        String tokenAjeno = impostor.generarToken(
                usuario(1L, "admin@canchas.com", "Administrador", Rol.ADMINISTRADOR));

        assertThat(servicio.verificar(tokenAjeno)).isNull();
    }

    @Test
    @DisplayName("un token manipulado se rechaza")
    void tokenManipulado() {
        String token = servicio.generarToken(
                usuario(2L, "carlos@mail.com", "Carlos Vera", Rol.USUARIO_FINAL));
        // Se altera el ultimo caracter de la firma.
        String manipulado = token.substring(0, token.length() - 1)
                + (token.endsWith("A") ? "B" : "A");

        assertThat(servicio.verificar(manipulado)).isNull();
    }

    @Test
    @DisplayName("un token ya vencido se rechaza")
    void tokenVencido() {
        // Vigencia negativa: el token nace expirado.
        JwtService vencido = new JwtService(new JwtProperties(CLAVE, -1, "ms-usuarios"));
        String token = vencido.generarToken(
                usuario(2L, "carlos@mail.com", "Carlos Vera", Rol.USUARIO_FINAL));

        assertThat(servicio.verificar(token)).isNull();
    }

    @Test
    @DisplayName("una cadena que no es un token se rechaza sin lanzar excepcion")
    void basuraComoToken() {
        assertThat(servicio.verificar("esto-no-es-un-jwt")).isNull();
        assertThat(servicio.verificar("")).isNull();
        assertThat(servicio.verificar("a.b.c")).isNull();
    }

    @Test
    @DisplayName("la vigencia informada al cliente coincide con la configurada")
    void vigenciaInformada() {
        assertThat(servicio.segundosDeVigencia()).isEqualTo(480 * 60);
        assertThat(new JwtService(new JwtProperties(CLAVE, 60, "ms-usuarios")).segundosDeVigencia())
                .isEqualTo(3600);
    }
}
