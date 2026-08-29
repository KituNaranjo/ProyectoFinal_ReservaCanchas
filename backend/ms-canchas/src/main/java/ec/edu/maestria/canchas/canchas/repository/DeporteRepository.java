package ec.edu.maestria.canchas.canchas.repository;
import ec.edu.maestria.canchas.canchas.domain.Deporte;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeporteRepository extends JpaRepository<Deporte, Long> {
    Optional<Deporte> findByCodigoIgnoreCase(String codigo);
    List<Deporte> findAllByOrderByNombreAsc();
}
