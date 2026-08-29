package ec.edu.maestria.canchas.reservas.exception;

/** Recurso inexistente: se traduce a HTTP 404 (Not Found). */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
