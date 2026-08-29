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

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey clave;
    private final JwtProperties propiedades;

    public JwtService(JwtProperties propiedades) {
        this.propiedades = propiedades;
        this.clave = Keys.hmacShaKeyFor(propiedades.secret().getBytes(StandardCharsets.UTF_8));
    }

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

    public long segundosDeVigencia() {
        return Duration.ofMinutes(propiedades.expiracionMinutos()).toSeconds();
    }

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
