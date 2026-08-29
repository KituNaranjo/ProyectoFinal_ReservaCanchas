package ec.edu.maestria.canchas.reservas.dto;

/** Estado de un bloque horario dentro de la grilla de disponibilidad. */
public enum EstadoBloque {

    /** Libre y reservable. */
    DISPONIBLE,
    /** Ya existe una reserva confirmada sobre el bloque (RN-02). */
    OCUPADO,
    /** La cancha esta en mantenimiento durante ese bloque. */
    BLOQUEADO,
    /** El bloque ya transcurrio o la cancha esta inactiva. */
    NO_DISPONIBLE
}
