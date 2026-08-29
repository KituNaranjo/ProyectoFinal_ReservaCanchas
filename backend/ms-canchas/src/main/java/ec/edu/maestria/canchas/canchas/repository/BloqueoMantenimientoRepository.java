package ec.edu.maestria.canchas.canchas.repository;
import ec.edu.maestria.canchas.canchas.domain.BloqueoMantenimiento;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BloqueoMantenimientoRepository extends JpaRepository<BloqueoMantenimiento, Long> {

    List<BloqueoMantenimiento> findByCanchaIdAndFechaOrderByHoraInicioAsc(Long canchaId, LocalDate fecha);

    List<BloqueoMantenimiento> findByCanchaIdAndFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(
            Long canchaId, LocalDate desde);
}
