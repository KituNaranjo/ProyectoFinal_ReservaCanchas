package ec.edu.maestria.canchas.reportes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ms-reportes: modulo de solo lectura para el administrador.
 *
 * <p>No posee base de datos propia. Compone los indicadores a partir de los
 * agregados que publica ms-reservas y del catalogo de ms-canchas, respetando
 * la independencia de datos entre microservicios.</p>
 */
@SpringBootApplication
public class MsReportesApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsReportesApplication.class, args);
    }
}
