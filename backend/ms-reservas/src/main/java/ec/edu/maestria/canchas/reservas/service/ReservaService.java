package ec.edu.maestria.canchas.reservas.service;

import ec.edu.maestria.canchas.reservas.client.CanchaDto;
import ec.edu.maestria.canchas.reservas.client.CanchasClient;
import ec.edu.maestria.canchas.reservas.config.ReservasProperties;
import ec.edu.maestria.canchas.reservas.domain.EstadoReserva;
import ec.edu.maestria.canchas.reservas.domain.Reserva;
import ec.edu.maestria.canchas.reservas.dto.CancelarReservaRequest;
import ec.edu.maestria.canchas.reservas.dto.CrearReservaRequest;
import ec.edu.maestria.canchas.reservas.dto.ReservaResponse;
import ec.edu.maestria.canchas.reservas.exception.OperacionNoPermitidaException;
import ec.edu.maestria.canchas.reservas.exception.RecursoNoEncontradoException;
import ec.edu.maestria.canchas.reservas.exception.ReglaNegocioException;
import ec.edu.maestria.canchas.reservas.repository.EstadoReservaRepository;
import ec.edu.maestria.canchas.reservas.repository.ReservaRepository;
import ec.edu.maestria.canchas.reservas.security.UsuarioAutenticado;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creacion, consulta y cancelacion de reservas.
 *
 * <p>Aqui viven las reglas de negocio del alcance funcional:</p>
 * <ul>
 *   <li>RN-01: la reserva ocupa un bloque de la grilla de la cancha.</li>
 *   <li>RN-02: no se admite solapamiento sobre el mismo bloque.</li>
 *   <li>RN-03: cancela el dueno de la reserva o un administrador.</li>
 *   <li>RN-04: no se cancelan reservas ya iniciadas.</li>
 *   <li>RN-05: al cancelar, el bloque queda libre de inmediato.</li>
 *   <li>RN-06: tope configurable de reservas activas por usuario.</li>
 *   <li>RN-08: toda reserva tiene estado Confirmada, Cancelada o Finalizada.</li>
 * </ul>
 */
@Service
public class ReservaService {

    private static final Logger log = LoggerFactory.getLogger(ReservaService.class);

    private final ReservaRepository reservaRepository;
    private final EstadoReservaRepository estadoRepository;
    private final CanchasClient canchasClient;
    private final ReservasProperties propiedades;

    public ReservaService(ReservaRepository reservaRepository,
                          EstadoReservaRepository estadoRepository,
                          CanchasClient canchasClient,
                          ReservasProperties propiedades) {
        this.reservaRepository = reservaRepository;
        this.estadoRepository = estadoRepository;
        this.canchasClient = canchasClient;
        this.propiedades = propiedades;
    }

    // ------------------------------------------------------------------ crear

    @Transactional
    public ReservaResponse crear(CrearReservaRequest solicitud, UsuarioAutenticado usuario) {
        CanchaDto cancha = canchasClient.obtenerCancha(solicitud.canchaId());
        validarCancha(cancha);
        validarFecha(solicitud.fecha());
        LocalTime horaFin = validarBloque(cancha, solicitud.fecha(), solicitud.horaInicio());
        validarSinMantenimiento(cancha, solicitud.fecha(), solicitud.horaInicio(), horaFin);
        validarTopeDeReservasActivas(usuario);
        validarBloqueLibre(solicitud);

        Reserva reserva = new Reserva();
        reserva.setCanchaId(cancha.id());
        reserva.setCanchaNombre(cancha.nombre());
        reserva.setDeporteCodigo(cancha.deporteCodigo());
        reserva.setUsuarioId(usuario.id());
        reserva.setUsuarioEmail(usuario.email());
        reserva.setFecha(solicitud.fecha());
        reserva.setHoraInicio(solicitud.horaInicio());
        reserva.setHoraFin(horaFin);
        reserva.setEstado(estado(EstadoReserva.ID_CONFIRMADA));

        try {
            reservaRepository.saveAndFlush(reserva);
        } catch (DataIntegrityViolationException e) {
            // RN-02: el indice unico parcial de la base cierra la ventana de
            // carrera entre dos solicitudes simultaneas sobre el mismo bloque.
            throw new ReglaNegocioException("El bloque " + solicitud.horaInicio()
                    + " de " + cancha.nombre() + " acaba de ser reservado por otro usuario");
        }
        log.info("Reserva {} creada por {} en {} el {} {}", reserva.getId(), usuario.email(),
                cancha.nombre(), solicitud.fecha(), solicitud.horaInicio());
        return ReservaResponse.desde(reserva, esCancelable(reserva, usuario));
    }

    private void validarCancha(CanchaDto cancha) {
        if (!cancha.activa()) {
            throw new ReglaNegocioException(
                    "La cancha " + cancha.nombre() + " esta inactiva y no admite reservas");
        }
    }

    private void validarFecha(LocalDate fecha) {
        LocalDate hoy = LocalDate.now();
        if (fecha.isBefore(hoy)) {
            throw new ReglaNegocioException("No se pueden crear reservas en fechas pasadas");
        }
        LocalDate limite = hoy.plusDays(propiedades.diasAnticipacionMaxima());
        if (fecha.isAfter(limite)) {
            throw new ReglaNegocioException("Solo se puede reservar con hasta "
                    + propiedades.diasAnticipacionMaxima() + " dias de anticipacion (hasta el " + limite + ")");
        }
    }

    /** RN-01: la hora solicitada debe coincidir con el inicio de un bloque de la grilla. */
    private LocalTime validarBloque(CanchaDto cancha, LocalDate fecha, LocalTime horaInicio) {
        if (!GrillaHoraria.esInicioDeBloque(cancha, horaInicio)) {
            throw new ReglaNegocioException("La hora " + horaInicio + " no corresponde a un bloque valido de "
                    + cancha.nombre() + " (atencion de " + cancha.horaApertura() + " a " + cancha.horaCierre()
                    + " en bloques de " + cancha.duracionBloqueMinutos() + " minutos)");
        }
        if (!LocalDateTime.of(fecha, horaInicio).isAfter(LocalDateTime.now())) {
            throw new ReglaNegocioException("El bloque solicitado ya comenzo o ya transcurrio");
        }
        return GrillaHoraria.finDelBloque(cancha, horaInicio);
    }

    private void validarSinMantenimiento(CanchaDto cancha, LocalDate fecha,
                                         LocalTime horaInicio, LocalTime horaFin) {
        canchasClient.obtenerBloqueos(cancha.id(), fecha).stream()
                .filter(b -> b.cubre(horaInicio, horaFin))
                .findFirst()
                .ifPresent(b -> {
                    throw new ReglaNegocioException("La cancha esta en mantenimiento en ese horario: "
                            + b.motivo());
                });
    }

    /** RN-06: tope configurable de reservas confirmadas y futuras por usuario. */
    private void validarTopeDeReservasActivas(UsuarioAutenticado usuario) {
        long activas = reservaRepository.contarActivas(usuario.id(), LocalDate.now(), LocalTime.now());
        if (activas >= propiedades.maxActivasPorUsuario()) {
            throw new ReglaNegocioException("Ya tiene " + activas + " reservas activas y el maximo permitido es "
                    + propiedades.maxActivasPorUsuario() + ". Cancele una reserva antes de crear otra.");
        }
    }

    /** RN-02: comprobacion previa para devolver un mensaje claro antes de tocar la base. */
    private void validarBloqueLibre(CrearReservaRequest solicitud) {
        boolean ocupado = !reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                        solicitud.canchaId(), solicitud.fecha(), EstadoReserva.ID_CONFIRMADA).stream()
                .filter(r -> r.getHoraInicio().equals(solicitud.horaInicio()))
                .toList().isEmpty();
        if (ocupado) {
            throw new ReglaNegocioException("El bloque de las " + solicitud.horaInicio()
                    + " ya se encuentra reservado para esa cancha y fecha");
        }
    }

    // -------------------------------------------------------------- cancelar

    /**
     * Cancela una reserva. RN-03 decide quien puede hacerlo y RN-04 impide
     * cancelar una reserva que ya comenzo. Al pasar a CANCELADA la fila sale
     * del indice unico parcial y el bloque queda libre (RN-05).
     */
    @Transactional
    public ReservaResponse cancelar(Long reservaId, CancelarReservaRequest solicitud,
                                    UsuarioAutenticado usuario) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la reserva con id " + reservaId));

        if (!reserva.puedeSerCanceladaPor(usuario.id(), usuario.esAdministrador())) {
            throw new OperacionNoPermitidaException("Solo puede cancelar sus propias reservas");
        }
        if (!reserva.estaConfirmada()) {
            throw new ReglaNegocioException("La reserva ya se encuentra en estado "
                    + reserva.getEstado().getCodigo() + " y no puede cancelarse nuevamente");
        }
        if (!reserva.inicio().isAfter(LocalDateTime.now())) {
            throw new ReglaNegocioException("No se puede cancelar una reserva cuyo horario ya comenzo");
        }

        reserva.setEstado(estado(EstadoReserva.ID_CANCELADA));
        reserva.setFechaCancelacion(LocalDateTime.now());
        reserva.setCanceladaPor(usuario.email());
        reserva.setMotivoCancelacion(motivoDe(solicitud, usuario));
        log.info("Reserva {} cancelada por {}", reserva.getId(), usuario.email());
        return ReservaResponse.desde(reserva, false);
    }

    private String motivoDe(CancelarReservaRequest solicitud, UsuarioAutenticado usuario) {
        if (solicitud != null && solicitud.motivo() != null && !solicitud.motivo().isBlank()) {
            return solicitud.motivo().trim();
        }
        return usuario.esAdministrador()
                ? "Cancelada por el administrador"
                : "Cancelada por el usuario";
    }

    // -------------------------------------------------------------- consultas

    /** Historial completo del usuario autenticado. */
    @Transactional(readOnly = true)
    public List<ReservaResponse> misReservas(UsuarioAutenticado usuario) {
        return reservaRepository.findByUsuarioIdOrderByFechaDescHoraInicioDesc(usuario.id()).stream()
                .map(r -> ReservaResponse.desde(r, esCancelable(r, usuario)))
                .toList();
    }

    /**
     * Listado global para el administrador, con filtros opcionales por cancha
     * y por estado dentro del rango de fechas indicado.
     */
    @Transactional(readOnly = true)
    public List<ReservaResponse> listar(LocalDate desde, LocalDate hasta, Long canchaId,
                                        String estadoCodigo, UsuarioAutenticado usuario) {
        return reservaRepository.findByFechaBetweenOrderByFechaDescHoraInicioDesc(desde, hasta).stream()
                .filter(r -> canchaId == null || r.getCanchaId().equals(canchaId))
                .filter(r -> estadoCodigo == null || estadoCodigo.isBlank()
                        || r.getEstado().getCodigo().equalsIgnoreCase(estadoCodigo.trim()))
                .map(r -> ReservaResponse.desde(r, esCancelable(r, usuario)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ReservaResponse obtener(Long reservaId, UsuarioAutenticado usuario) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la reserva con id " + reservaId));
        if (!usuario.esAdministrador() && !reserva.getUsuarioId().equals(usuario.id())) {
            throw new OperacionNoPermitidaException("Solo puede consultar sus propias reservas");
        }
        return ReservaResponse.desde(reserva, esCancelable(reserva, usuario));
    }

    // ------------------------------------------------------------------ RN-08

    /**
     * Marca como FINALIZADA toda reserva confirmada cuyo bloque ya termino.
     * Se ejecuta periodicamente y tambien al arrancar el microservicio.
     */
    @Transactional
    public int finalizarVencidas() {
        int actualizadas = reservaRepository.finalizarVencidas(LocalDate.now(), LocalTime.now());
        if (actualizadas > 0) {
            log.info("RN-08: {} reservas pasaron a estado FINALIZADA", actualizadas);
        }
        return actualizadas;
    }

    // ----------------------------------------------------------------- apoyo

    /** RN-03 + RN-04 evaluadas juntas, tal como las necesita el frontend. */
    private boolean esCancelable(Reserva reserva, UsuarioAutenticado usuario) {
        return reserva.estaConfirmada()
                && reserva.inicio().isAfter(LocalDateTime.now())
                && reserva.puedeSerCanceladaPor(usuario.id(), usuario.esAdministrador());
    }

    private EstadoReserva estado(long id) {
        return estadoRepository.findById(id).orElseThrow(() -> new IllegalStateException(
                "El catalogo estado_reserva no esta inicializado: falta el id " + id));
    }
}
