package ec.edu.maestria.canchas.reservas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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
