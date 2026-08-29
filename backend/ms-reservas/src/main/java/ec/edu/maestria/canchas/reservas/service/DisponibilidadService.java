package ec.edu.maestria.canchas.reservas.service;

import ec.edu.maestria.canchas.reservas.client.BloqueoDto;
import ec.edu.maestria.canchas.reservas.client.CanchaDto;
import ec.edu.maestria.canchas.reservas.client.CanchasClient;
import ec.edu.maestria.canchas.reservas.domain.EstadoReserva;
import ec.edu.maestria.canchas.reservas.domain.Reserva;
import ec.edu.maestria.canchas.reservas.dto.BloqueHorarioResponse;
import ec.edu.maestria.canchas.reservas.dto.DisponibilidadResponse;
import ec.edu.maestria.canchas.reservas.dto.EstadoBloque;
import ec.edu.maestria.canchas.reservas.repository.ReservaRepository;
import ec.edu.maestria.canchas.reservas.security.UsuarioAutenticado;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Construye la grilla de disponibilidad de una cancha en una fecha.
 *
 * <p>Combina tres fuentes: el horario de atencion (ms-canchas), los bloqueos de
 * mantenimiento (ms-canchas) y las reservas confirmadas (base local).</p>
 */
@Service
public class DisponibilidadService {

    private final CanchasClient canchasClient;
    private final ReservaRepository reservaRepository;

    public DisponibilidadService(CanchasClient canchasClient, ReservaRepository reservaRepository) {
        this.canchasClient = canchasClient;
        this.reservaRepository = reservaRepository;
    }

    @Transactional(readOnly = true)
    public DisponibilidadResponse consultar(Long canchaId, LocalDate fecha, UsuarioAutenticado solicitante) {
        CanchaDto cancha = canchasClient.obtenerCancha(canchaId);
        List<BloqueoDto> bloqueos = cancha.activa()
                ? canchasClient.obtenerBloqueos(canchaId, fecha)
                : List.of();

        Map<LocalTime, Reserva> ocupacion = reservaRepository
                .findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                        canchaId, fecha, EstadoReserva.ID_CONFIRMADA).stream()
                .collect(Collectors.toMap(Reserva::getHoraInicio, Function.identity(), (a, b) -> a));

        LocalDateTime ahora = LocalDateTime.now();
        List<BloqueHorarioResponse> bloques = new ArrayList<>();
        for (GrillaHoraria.Bloque bloque : GrillaHoraria.bloquesDe(cancha)) {
            bloques.add(evaluar(bloque, cancha, fecha, ahora, bloqueos, ocupacion, solicitante));
        }

        long disponibles = bloques.stream()
                .filter(b -> b.estado() == EstadoBloque.DISPONIBLE)
                .count();

        return new DisponibilidadResponse(
                cancha.id(), cancha.nombre(), cancha.deporteCodigo(), cancha.deporteNombre(),
                fecha, cancha.horaApertura(), cancha.horaCierre(), cancha.duracionBloqueMinutos(),
                disponibles, bloques);
    }

    /**
     * Prioridad de estados: una cancha inactiva o un bloque ya transcurrido
     * anulan el bloque; el mantenimiento manda sobre la disponibilidad; y una
     * reserva confirmada lo marca como ocupado (RN-02).
     */
    private BloqueHorarioResponse evaluar(GrillaHoraria.Bloque bloque,
                                          CanchaDto cancha,
                                          LocalDate fecha,
                                          LocalDateTime ahora,
                                          List<BloqueoDto> bloqueos,
                                          Map<LocalTime, Reserva> ocupacion,
                                          UsuarioAutenticado solicitante) {
        LocalTime inicio = bloque.inicio();
        LocalTime fin = bloque.fin();

        if (!cancha.activa()) {
            return BloqueHorarioResponse.de(inicio, fin, EstadoBloque.NO_DISPONIBLE, "Cancha inactiva");
        }

        Reserva reserva = ocupacion.get(inicio);
        if (reserva != null) {
            boolean esMia = reserva.getUsuarioId().equals(solicitante.id());
            boolean puedeVerDetalle = esMia || solicitante.esAdministrador();
            String detalle = puedeVerDetalle
                    ? "Reservado por " + reserva.getUsuarioEmail()
                    : "Reservado";
            return BloqueHorarioResponse.ocupado(inicio, fin, detalle,
                    puedeVerDetalle ? reserva.getId() : null, esMia);
        }

        BloqueoDto bloqueo = bloqueos.stream()
                .filter(b -> b.cubre(inicio, fin))
                .findFirst()
                .orElse(null);
        if (bloqueo != null) {
            return BloqueHorarioResponse.de(inicio, fin, EstadoBloque.BLOQUEADO,
                    "Mantenimiento: " + bloqueo.motivo());
        }

        if (!LocalDateTime.of(fecha, inicio).isAfter(ahora)) {
            return BloqueHorarioResponse.de(inicio, fin, EstadoBloque.NO_DISPONIBLE, "Horario ya transcurrido");
        }
        return BloqueHorarioResponse.libre(inicio, fin);
    }
}
