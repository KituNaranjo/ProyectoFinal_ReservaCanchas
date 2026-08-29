package ec.edu.maestria.canchas.reservas.repository;

import ec.edu.maestria.canchas.reservas.domain.EstadoReserva;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EstadoReservaRepository extends JpaRepository<EstadoReserva, Long> {

    Optional<EstadoReserva> findByCodigo(String codigo);
}
