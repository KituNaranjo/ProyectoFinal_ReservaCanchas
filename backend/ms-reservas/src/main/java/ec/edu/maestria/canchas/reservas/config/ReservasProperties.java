package ec.edu.maestria.canchas.reservas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parametros de negocio configurables (prefijo {@code app.reservas}).
 *
 * @param maxActivasPorUsuario  RN-06: tope de reservas confirmadas y futuras por usuario
 * @param diasAnticipacionMaxima ventana maxima de anticipacion para reservar
 */
@ConfigurationProperties(prefix = "app.reservas")
public record ReservasProperties(int maxActivasPorUsuario, int diasAnticipacionMaxima) {
}
