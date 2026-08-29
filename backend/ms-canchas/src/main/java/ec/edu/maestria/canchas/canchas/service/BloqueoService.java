package ec.edu.maestria.canchas.canchas.service;
import ec.edu.maestria.canchas.canchas.domain.BloqueoMantenimiento;
import ec.edu.maestria.canchas.canchas.domain.Cancha;
import ec.edu.maestria.canchas.canchas.dto.BloqueoRequest;
import ec.edu.maestria.canchas.canchas.dto.BloqueoResponse;
import ec.edu.maestria.canchas.canchas.exception.RecursoNoEncontradoException;
import ec.edu.maestria.canchas.canchas.exception.ReglaNegocioException;
import ec.edu.maestria.canchas.canchas.repository.BloqueoMantenimientoRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BloqueoService {
    private final BloqueoMantenimientoRepository bloqueoRepository;
    private final CanchaService canchaService;
    public BloqueoService(BloqueoMantenimientoRepository bloqueoRepository, CanchaService canchaService) {
        this.bloqueoRepository = bloqueoRepository;
        this.canchaService = canchaService;
    }

    @Transactional(readOnly = true)
    public List<BloqueoResponse> listar(Long canchaId, LocalDate fecha) {
        canchaService.buscar(canchaId);
        List<BloqueoMantenimiento> bloqueos = (fecha != null)
                ? bloqueoRepository.findByCanchaIdAndFechaOrderByHoraInicioAsc(canchaId, fecha)
                : bloqueoRepository.findByCanchaIdAndFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(
                        canchaId, LocalDate.now());
        return bloqueos.stream().map(BloqueoResponse::desde).toList();
    }

    @Transactional
    public BloqueoResponse crear(Long canchaId, BloqueoRequest solicitud) {
        Cancha cancha = canchaService.buscar(canchaId);
        if (!solicitud.horaFin().isAfter(solicitud.horaInicio())) {
            throw new ReglaNegocioException("La hora de fin debe ser posterior a la hora de inicio");
        }
        boolean yaBloqueado = bloqueoRepository
                .findByCanchaIdAndFechaOrderByHoraInicioAsc(canchaId, solicitud.fecha()).stream()
                .anyMatch(b -> b.seSolapaCon(solicitud.horaInicio(), solicitud.horaFin()));
        if (yaBloqueado) {
            throw new ReglaNegocioException(
                    "Ya existe un bloqueo que se solapa con esa franja en la fecha indicada");
        }
        BloqueoMantenimiento bloqueo = new BloqueoMantenimiento();
        bloqueo.setCancha(cancha);
        bloqueo.setFecha(solicitud.fecha());
        bloqueo.setHoraInicio(solicitud.horaInicio());
        bloqueo.setHoraFin(solicitud.horaFin());
        bloqueo.setMotivo(solicitud.motivo().trim());
        bloqueoRepository.save(bloqueo);
        return BloqueoResponse.desde(bloqueo);
    }

    @Transactional
    public void eliminar(Long bloqueoId) {
        if (!bloqueoRepository.existsById(bloqueoId)) {
            throw new RecursoNoEncontradoException("No existe el bloqueo con id " + bloqueoId);
        }
        bloqueoRepository.deleteById(bloqueoId);
    }
}
