package ec.edu.maestria.canchas.reservas.exception;

/**
 * El usuario esta autenticado pero no es dueno del recurso ni administrador
 * (RN-03): se traduce a HTTP 403 (Forbidden).
 */
public class OperacionNoPermitidaException extends RuntimeException {

    public OperacionNoPermitidaException(String mensaje) {
        super(mensaje);
    }
}
