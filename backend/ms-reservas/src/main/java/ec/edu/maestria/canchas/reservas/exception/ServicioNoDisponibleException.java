package ec.edu.maestria.canchas.reservas.exception;

/**
 * Un microservicio del que dependemos no responde: se traduce a HTTP 503, para
 * distinguir una caida de infraestructura de un error del usuario.
 */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
