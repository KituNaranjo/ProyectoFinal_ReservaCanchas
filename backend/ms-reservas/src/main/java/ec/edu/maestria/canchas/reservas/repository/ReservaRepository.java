package ec.edu.maestria.canchas.reservas.repository;

import ec.edu.maestria.canchas.reservas.domain.Reserva;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
            Long canchaId, LocalDate fecha, Long estadoId);

    List<Reserva> findByUsuarioIdOrderByFechaDescHoraInicioDesc(Long usuarioId);

    List<Reserva> findByFechaBetweenOrderByFechaDescHoraInicioDesc(LocalDate desde, LocalDate hasta);

    @Query("""
            SELECT COUNT(r) FROM Reserva r
            WHERE r.usuarioId = :usuarioId
              AND r.estado.id = 1
              AND (r.fecha > :hoy OR (r.fecha = :hoy AND r.horaInicio > :ahora))
            """)
    long contarActivas(@Param("usuarioId") Long usuarioId,
                       @Param("hoy") LocalDate hoy,
                       @Param("ahora") java.time.LocalTime ahora);

    @Modifying
    @Query("""
            UPDATE Reserva r
            SET r.estado = (SELECT e FROM EstadoReserva e WHERE e.id = 3)
            WHERE r.estado.id = 1
              AND (r.fecha < :hoy OR (r.fecha = :hoy AND r.horaFin <= :ahora))
            """)
    int finalizarVencidas(@Param("hoy") LocalDate hoy, @Param("ahora") java.time.LocalTime ahora);

    List<Reserva> findByEstado_IdAndFechaCancelacionBetween(
            Long estadoId, LocalDateTime desde, LocalDateTime hasta);
}
