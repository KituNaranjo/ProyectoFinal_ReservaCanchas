package ec.edu.maestria.canchas.usuarios.security;

import ec.edu.maestria.canchas.usuarios.config.JwtProperties;
import ec.edu.maestria.canchas.usuarios.domain.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Emision y verificacion de tokens JWT firmados con HMAC-SHA256.
 *
 * <p>ms-usuarios es el unico emisor. Los microservicios ms-canchas, ms-reservas
 * y ms-reportes comparten la misma clave y solo verifican la firma, lo que evita
 * una llamada remota de validacion en cada peticion.</p>
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey clave;
    private final JwtProperties propiedades;

    public JwtService(JwtProperties propiedades) {
        this.propiedades = propiedades;
        this.clave = Keys.hmacShaKeyFor(propiedades.secret().getBytes(StandardCharsets.UTF_8));
    }

    /** Genera el token de acceso para un usuario ya autenticado. */
    public String generarToken(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant expira = ahora.plus(Duration.ofMinutes(propiedades.expiracionMinutos()));
        return Jwts.builder()
                .issuer(propiedades.emisor())
                .subject(usuario.getEmail())
                .claim("uid", usuario.getId())
                .claim("nombre", usuario.getNombre())
                .claim("rol", usuario.getRol().getCodigo())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(expira))
                .signWith(clave)
                .compact();
    }

    /** Segundos de vigencia del token, para informarlos al cliente. */
    public long segundosDeVigencia() {
        return Duration.ofMinutes(propiedades.expiracionMinutos()).toSeconds();
    }

    /**
     * Verifica firma y vigencia del token.
     *
     * @return la identidad contenida en el token, o {@code null} si es invalido.
     */
    public UsuarioAutenticado verificar(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return new UsuarioAutenticado(
                    claims.get("uid", Number.class).longValue(),
                    claims.getSubject(),
                    claims.get("nombre", String.class),
                    claims.get("rol", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Token JWT rechazado: {}", e.getMessage());
            return null;
        }
    }
}
