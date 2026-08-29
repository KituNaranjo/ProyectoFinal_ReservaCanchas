package ec.edu.maestria.canchas.reservas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Catalogo de estados de una reserva (RN-08).
 *
 * <p>Los identificadores son fijos porque forman parte del contrato del
 * esquema: el indice parcial {@code ux_reserva_bloque_confirmado} filtra por
 * {@code estado_id = 1}.</p>
 */
@Entity
@Table(name = "estado_reserva")
@Getter
@Setter
@NoArgsConstructor
public class EstadoReserva {

    public static final long ID_CONFIRMADA = 1L;
    public static final long ID_CANCELADA = 2L;
    public static final long ID_FINALIZADA = 3L;

    public static final String CONFIRMADA = "CONFIRMADA";
    public static final String CANCELADA = "CANCELADA";
    public static final String FINALIZADA = "FINALIZADA";

    @Id
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "codigo", nullable = false, length = 20, unique = true)
    private String codigo;

    @Column(name = "descripcion", nullable = false, length = 120)
    private String descripcion;
}
