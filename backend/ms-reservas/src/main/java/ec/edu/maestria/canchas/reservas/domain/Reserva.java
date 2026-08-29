package ec.edu.maestria.canchas.reservas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Reserva de un bloque horario sobre una cancha (RN-01).
 *
 * <p>{@code canchaId} y {@code usuarioId} son referencias logicas a otras bases
 * de datos: no hay FK fisica porque cada microservicio es dueno de su esquema.
 * El nombre de la cancha, el deporte y el email del usuario se copian al
 * reservar para que el historico siga siendo legible aunque el catalogo cambie
 * despues.</p>
 */
@Entity
@Table(name = "reserva")
@Getter
@Setter
@NoArgsConstructor
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cancha_id", nullable = false)
    private Long canchaId;

    @Column(name = "cancha_nombre", nullable = false, length = 80)
    private String canchaNombre;

    @Column(name = "deporte_codigo", nullable = false, length = 20)
    private String deporteCodigo;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "usuario_email", nullable = false, length = 180)
    private String usuarioEmail;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "estado_id", nullable = false)
    private EstadoReserva estado;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_cancelacion")
    private LocalDateTime fechaCancelacion;

    @Column(name = "cancelada_por", length = 180)
    private String canceladaPor;

    @Column(name = "motivo_cancelacion", length = 200)
    private String motivoCancelacion;

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    /** Instante en que comienza el bloque reservado. */
    public LocalDateTime inicio() {
        return LocalDateTime.of(fecha, horaInicio);
    }

    /** Instante en que termina el bloque reservado. */
    public LocalDateTime fin() {
        return LocalDateTime.of(fecha, horaFin);
    }

    public boolean estaConfirmada() {
        return EstadoReserva.ID_CONFIRMADA == estado.getId();
    }

    /** RN-03: solo el dueno de la reserva o un administrador pueden cancelarla. */
    public boolean puedeSerCanceladaPor(Long usuarioId, boolean esAdministrador) {
        return esAdministrador || this.usuarioId.equals(usuarioId);
    }
}
