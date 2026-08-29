package ec.edu.maestria.canchas.reservas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.reservas")
public record ReservasProperties(int maxActivasPorUsuario, int diasAnticipacionMaxima) {
}
