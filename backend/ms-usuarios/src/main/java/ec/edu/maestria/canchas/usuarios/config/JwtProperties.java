package ec.edu.maestria.canchas.usuarios.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parametros de firma y vigencia del token JWT (prefijo {@code app.jwt}).
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expiracionMinutos, String emisor) {
}
