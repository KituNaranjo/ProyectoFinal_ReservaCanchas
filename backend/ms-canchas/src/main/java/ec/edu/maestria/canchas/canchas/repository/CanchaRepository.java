package ec.edu.maestria.canchas.canchas.repository;
import ec.edu.maestria.canchas.canchas.domain.Cancha;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CanchaRepository extends JpaRepository<Cancha, Long> {
    boolean existsByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
    List<Cancha> findAllByOrderByDeporte_NombreAscNombreAsc();
}
