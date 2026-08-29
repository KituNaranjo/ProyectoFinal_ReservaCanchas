package ec.edu.maestria.canchas.reportes.exception;

/** Rango de fechas incoherente u otro parametro invalido: se traduce a HTTP 400. */
public class ParametroInvalidoException extends RuntimeException {

    public ParametroInvalidoException(String mensaje) {
        super(mensaje);
    }
}
