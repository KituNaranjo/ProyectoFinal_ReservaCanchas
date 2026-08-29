package ec.edu.maestria.canchas.usuarios.exception;

/**
 * Credenciales incorrectas o usuario inactivo: se traduce a HTTP 401.
 */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
