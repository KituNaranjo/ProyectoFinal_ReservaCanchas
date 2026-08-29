package ec.edu.maestria.canchas.reportes.exception;

/** Un microservicio origen no responde: se traduce a HTTP 503. */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
