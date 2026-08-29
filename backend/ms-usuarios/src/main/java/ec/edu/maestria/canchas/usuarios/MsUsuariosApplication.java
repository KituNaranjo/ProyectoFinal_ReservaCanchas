package ec.edu.maestria.canchas.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * ms-usuarios: registro, autenticacion y gestion de usuarios y roles.
 *
 * <p>Es el unico microservicio que emite tokens JWT; los demas se limitan a
 * validarlos con la misma clave compartida.</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class MsUsuariosApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsUsuariosApplication.class, args);
    }
}
