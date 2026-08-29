package ec.edu.maestria.canchas.canchas.service;
import ec.edu.maestria.canchas.canchas.domain.Cancha;
import ec.edu.maestria.canchas.canchas.domain.Deporte;
import ec.edu.maestria.canchas.canchas.dto.CanchaRequest;
import ec.edu.maestria.canchas.canchas.dto.CanchaResponse;
import ec.edu.maestria.canchas.canchas.dto.DeporteResponse;
import ec.edu.maestria.canchas.canchas.exception.RecursoNoEncontradoException;
import ec.edu.maestria.canchas.canchas.exception.ReglaNegocioException;
import ec.edu.maestria.canchas.canchas.repository.CanchaRepository;
import ec.edu.maestria.canchas.canchas.repository.DeporteRepository;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CanchaService {
    private static final Logger log = LoggerFactory.getLogger(CanchaService.class);
    private static final Set<Integer> DURACIONES_VALIDAS = Set.of(30, 60, 90, 120);
    private final CanchaRepository canchaRepository;
    private final DeporteRepository deporteRepository;
    public CanchaService(CanchaRepository canchaRepository, DeporteRepository deporteRepository) {
        this.canchaRepository = canchaRepository;
        this.deporteRepository = deporteRepository;
    }

    @Transactional(readOnly = true)
    public List<DeporteResponse> listarDeportes() {
        return deporteRepository.findAllByOrderByNombreAsc().stream()
                .map(DeporteResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CanchaResponse> listar(String deporteCodigo, Boolean activa) {
        return canchaRepository.findAllByOrderByDeporte_NombreAscNombreAsc().stream()
                .filter(c -> deporteCodigo == null || deporteCodigo.isBlank()
                        || c.getDeporte().getCodigo().equalsIgnoreCase(deporteCodigo.trim()))
                .filter(c -> activa == null || c.isActiva() == activa)
                .map(CanchaResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public CanchaResponse obtener(Long id) {
        return CanchaResponse.desde(buscar(id));
    }

    @Transactional
    public CanchaResponse crear(CanchaRequest solicitud) {
        validar(solicitud);
        if (canchaRepository.existsByNombreIgnoreCase(solicitud.nombre().trim())) {
            throw new ReglaNegocioException("Ya existe una cancha con el nombre " + solicitud.nombre());
        }
        Cancha cancha = new Cancha();
        aplicar(solicitud, cancha);
        cancha.setActiva(true);
        canchaRepository.save(cancha);
        log.info("Cancha creada: {} ({})", cancha.getNombre(), cancha.getDeporte().getCodigo());
        return CanchaResponse.desde(cancha);
    }

    @Transactional
    public CanchaResponse actualizar(Long id, CanchaRequest solicitud) {
        validar(solicitud);
        Cancha cancha = buscar(id);
        if (canchaRepository.existsByNombreIgnoreCaseAndIdNot(solicitud.nombre().trim(), id)) {
            throw new ReglaNegocioException("Ya existe otra cancha con el nombre " + solicitud.nombre());
        }
        aplicar(solicitud, cancha);
        return CanchaResponse.desde(cancha);
    }

    @Transactional
    public CanchaResponse cambiarEstado(Long id, boolean activa) {
        Cancha cancha = buscar(id);
        cancha.setActiva(activa);
        log.info("Cancha {} {}", cancha.getNombre(), activa ? "activada" : "inactivada");
        return CanchaResponse.desde(cancha);
    }

    Cancha buscar(Long id) {
        return canchaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cancha con id " + id));
    }

    private void validar(CanchaRequest solicitud) {
        if (!DURACIONES_VALIDAS.contains(solicitud.duracionBloqueMinutos())) {
            throw new ReglaNegocioException(
                    "La duracion del bloque debe ser 30, 60, 90 o 120 minutos");
        }
        if (!solicitud.horaCierre().isAfter(solicitud.horaApertura())) {
            throw new ReglaNegocioException(
                    "La hora de cierre debe ser posterior a la hora de apertura");
        }
        long minutosAtencion = Duration.between(solicitud.horaApertura(), solicitud.horaCierre()).toMinutes();
        if (minutosAtencion < solicitud.duracionBloqueMinutos()) {
            throw new ReglaNegocioException("El horario de atencion (" + minutosAtencion
                    + " min) no alcanza para un bloque de " + solicitud.duracionBloqueMinutos() + " min");
        }
    }

    private void aplicar(CanchaRequest solicitud, Cancha cancha) {
        Deporte deporte = deporteRepository.findByCodigoIgnoreCase(solicitud.deporteCodigo().trim())
                .orElseThrow(() -> new ReglaNegocioException(
                        "El deporte " + solicitud.deporteCodigo() + " no existe en el catalogo"));
        cancha.setNombre(solicitud.nombre().trim());
        cancha.setDeporte(deporte);
        cancha.setHoraApertura(solicitud.horaApertura());
        cancha.setHoraCierre(solicitud.horaCierre());
        cancha.setDuracionBloqueMinutos(solicitud.duracionBloqueMinutos());
        cancha.setUbicacion(solicitud.ubicacion() == null || solicitud.ubicacion().isBlank()
                ? null : solicitud.ubicacion().trim());
    }
}
