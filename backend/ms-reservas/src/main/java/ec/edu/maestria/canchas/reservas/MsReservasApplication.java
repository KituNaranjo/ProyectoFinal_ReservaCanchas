package ec.edu.maestria.canchas.reservas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * ms-reservas: nucleo funcional del sistema.
 *
 * <p>Concentra la consulta de disponibilidad, la creacion y la cancelacion de
 * reservas, y es donde viven las reglas de negocio RN-01 a RN-08.</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class MsReservasApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsReservasApplication.class, args);
    }
}
