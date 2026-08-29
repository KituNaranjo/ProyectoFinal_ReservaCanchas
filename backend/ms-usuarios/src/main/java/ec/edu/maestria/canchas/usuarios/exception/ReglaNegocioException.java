package ec.edu.maestria.canchas.usuarios.exception;

/**
 * Violacion de una regla de negocio: se traduce a HTTP 409 (Conflict).
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
