package ec.edu.maestria.canchas.reservas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.maestria.canchas.reservas.client.BloqueoDto;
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
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Reglas de negocio del ciclo de vida de una reserva.
 *
 * <p>Se prueba el servicio con dobles de sus colaboradores: el objetivo es
 * verificar las decisiones de negocio, no la persistencia ni la integracion
 * HTTP, que ya cubren el indice de la base y las pruebas de extremo a
 * extremo.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ReservaService (RN-01 a RN-08)")
class ReservaServiceTest {

    private static final long ID_CARLOS = 2L;
    private static final long ID_MARIA = 3L;

    @Mock private ReservaRepository reservaRepository;
    @Mock private EstadoReservaRepository estadoRepository;
    @Mock private CanchasClient canchasClient;

    private ReservaService servicio;

    private final UsuarioAutenticado carlos =
            new UsuarioAutenticado(ID_CARLOS, "carlos@mail.com", "Carlos Vera", "USUARIO_FINAL");
    private final UsuarioAutenticado maria =
            new UsuarioAutenticado(ID_MARIA, "maria@mail.com", "Maria Suarez", "USUARIO_FINAL");
    private final UsuarioAutenticado administrador =
            new UsuarioAutenticado(1L, "admin@canchas.com", "Administrador", "ADMINISTRADOR");

    /** Cancha activa de 07:00 a 22:00 con bloques de una hora. */
    private static final CanchaDto PADEL_1 = new CanchaDto(
            1L, "Padel 1 - Cristal", "PADEL", "Padel",
            LocalTime.of(7, 0), LocalTime.of(22, 0), 60, "Bloque A", true);

    private static EstadoReserva estado(long id, String codigo) {
        EstadoReserva estado = new EstadoReserva();
        estado.setId(id);
        estado.setCodigo(codigo);
        estado.setDescripcion(codigo);
        return estado;
    }

    private static final EstadoReserva CONFIRMADA =
            estado(EstadoReserva.ID_CONFIRMADA, EstadoReserva.CONFIRMADA);
    private static final EstadoReserva CANCELADA =
            estado(EstadoReserva.ID_CANCELADA, EstadoReserva.CANCELADA);
    private static final EstadoReserva FINALIZADA =
            estado(EstadoReserva.ID_FINALIZADA, EstadoReserva.FINALIZADA);

    /** Manana a las 19:00: siempre en el futuro, sin importar cuando se ejecute la prueba. */
    private static LocalDate manana() {
        return LocalDate.now().plusDays(1);
    }

    private static CrearReservaRequest solicitud(LocalDate fecha, String hora) {
        return new CrearReservaRequest(1L, fecha, LocalTime.parse(hora));
    }

    private static Reserva reservaDe(Long usuarioId, String email, LocalDate fecha,
                                     String hora, EstadoReserva estado) {
        Reserva reserva = new Reserva();
        reserva.setId(100L);
        reserva.setCanchaId(1L);
        reserva.setCanchaNombre("Padel 1 - Cristal");
        reserva.setDeporteCodigo("PADEL");
        reserva.setUsuarioId(usuarioId);
        reserva.setUsuarioEmail(email);
        reserva.setFecha(fecha);
        reserva.setHoraInicio(LocalTime.parse(hora));
        reserva.setHoraFin(LocalTime.parse(hora).plusHours(1));
        reserva.setEstado(estado);
        return reserva;
    }

    @BeforeEach
    void prepararServicio() {
        servicio = new ReservaService(reservaRepository, estadoRepository, canchasClient,
                new ReservasProperties(3, 30));
    }

    /** Escenario habitual: cancha disponible, sin mantenimiento y usuario por debajo del tope. */
    private void escenarioFavorable() {
        lenient().when(canchasClient.obtenerCancha(1L)).thenReturn(PADEL_1);
        lenient().when(canchasClient.obtenerBloqueos(eq(1L), any())).thenReturn(List.of());
        lenient().when(reservaRepository.contarActivas(eq(ID_CARLOS), any(), any())).thenReturn(0L);
        lenient().when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA))).thenReturn(List.of());
        lenient().when(estadoRepository.findById(EstadoReserva.ID_CONFIRMADA))
                .thenReturn(Optional.of(CONFIRMADA));
        lenient().when(estadoRepository.findById(EstadoReserva.ID_CANCELADA))
                .thenReturn(Optional.of(CANCELADA));
    }

    // =====================================================================
    @Nested
    @DisplayName("crear una reserva")
    class Crear {

        @Test
        @DisplayName("confirma la reserva y calcula la hora de fin a partir de la grilla")
        void reservaValida() {
            escenarioFavorable();

            ReservaResponse respuesta = servicio.crear(solicitud(manana(), "19:00"), carlos);

            assertThat(respuesta.estado()).isEqualTo(EstadoReserva.CONFIRMADA);
            assertThat(respuesta.horaInicio()).isEqualTo(LocalTime.of(19, 0));
            assertThat(respuesta.horaFin()).isEqualTo(LocalTime.of(20, 0));
            assertThat(respuesta.cancelable()).isTrue();
            verify(reservaRepository).saveAndFlush(any(Reserva.class));
        }

        @Test
        @DisplayName("copia el nombre de la cancha y el email al reservar, para el historico")
        void copiaLosDatosDeContexto() {
            escenarioFavorable();

            ReservaResponse respuesta = servicio.crear(solicitud(manana(), "19:00"), carlos);

            assertThat(respuesta.canchaNombre()).isEqualTo("Padel 1 - Cristal");
            assertThat(respuesta.deporteCodigo()).isEqualTo("PADEL");
            assertThat(respuesta.usuarioEmail()).isEqualTo("carlos@mail.com");
        }

        @Test
        @DisplayName("RN-01: rechaza una hora desalineada con la grilla")
        void horaDesalineada() {
            escenarioFavorable();

            assertThatThrownBy(() -> servicio.crear(solicitud(manana(), "19:30"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("no corresponde a un bloque valido");
            verify(reservaRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("RN-01: rechaza una hora fuera del horario de atencion")
        void fueraDelHorario() {
            escenarioFavorable();

            assertThatThrownBy(() -> servicio.crear(solicitud(manana(), "23:00"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("no corresponde a un bloque valido");
        }

        @Test
        @DisplayName("RN-02: rechaza un bloque que ya tiene una reserva confirmada")
        void bloqueOcupado() {
            escenarioFavorable();
            when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                    eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA)))
                    .thenReturn(List.of(reservaDe(ID_MARIA, "maria@mail.com", manana(), "19:00", CONFIRMADA)));

            assertThatThrownBy(() -> servicio.crear(solicitud(manana(), "19:00"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("ya se encuentra reservado");
            verify(reservaRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("RN-02: una violacion del indice unico se traduce a regla de negocio, no a error 500")
        void carreraEntreDosSolicitudes() {
            // Dos peticiones simultaneas pueden pasar la comprobacion previa;
            // la garantia real la da el indice unico parcial de PostgreSQL y
            // el servicio debe convertir esa excepcion en un mensaje util.
            escenarioFavorable();
            when(reservaRepository.saveAndFlush(any(Reserva.class)))
                    .thenThrow(new DataIntegrityViolationException("ux_reserva_bloque_confirmado"));

            assertThatThrownBy(() -> servicio.crear(solicitud(manana(), "19:00"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("acaba de ser reservado por otro usuario");
        }

        @Test
        @DisplayName("rechaza una cancha inactiva")
        void canchaInactiva() {
            CanchaDto inactiva = new CanchaDto(1L, "Padel 3 - En obra", "PADEL", "Padel",
                    LocalTime.of(7, 0), LocalTime.of(22, 0), 60, null, false);
            when(canchasClient.obtenerCancha(1L)).thenReturn(inactiva);

            assertThatThrownBy(() -> servicio.crear(solicitud(manana(), "19:00"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("esta inactiva");
        }

        @Test
        @DisplayName("rechaza una fecha pasada")
        void fechaPasada() {
            escenarioFavorable();

            assertThatThrownBy(() ->
                    servicio.crear(solicitud(LocalDate.now().minusDays(1), "19:00"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("fechas pasadas");
        }

        @Test
        @DisplayName("rechaza una fecha mas alla de la ventana de anticipacion")
        void demasiadaAnticipacion() {
            escenarioFavorable();

            assertThatThrownBy(() ->
                    servicio.crear(solicitud(LocalDate.now().plusDays(31), "19:00"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("30 dias de anticipacion");
        }

        @Test
        @DisplayName("rechaza un bloque cubierto por un mantenimiento")
        void bloqueEnMantenimiento() {
            escenarioFavorable();
            when(canchasClient.obtenerBloqueos(eq(1L), any())).thenReturn(List.of(
                    new BloqueoDto(1L, 1L, manana(), LocalTime.of(18, 0), LocalTime.of(21, 0),
                            "Reacondicionamiento")));

            assertThatThrownBy(() -> servicio.crear(solicitud(manana(), "19:00"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("mantenimiento");
        }

        @Test
        @DisplayName("un mantenimiento que no toca el bloque no impide reservar")
        void mantenimientoEnOtraFranja() {
            escenarioFavorable();
            when(canchasClient.obtenerBloqueos(eq(1L), any())).thenReturn(List.of(
                    new BloqueoDto(1L, 1L, manana(), LocalTime.of(14, 0), LocalTime.of(17, 0),
                            "Reacondicionamiento")));

            assertThat(servicio.crear(solicitud(manana(), "19:00"), carlos).estado())
                    .isEqualTo(EstadoReserva.CONFIRMADA);
        }

        @Test
        @DisplayName("RN-06: rechaza la reserva cuando el usuario alcanzo el tope de activas")
        void topeDeReservasActivas() {
            escenarioFavorable();
            when(reservaRepository.contarActivas(eq(ID_CARLOS), any(), any())).thenReturn(3L);

            assertThatThrownBy(() -> servicio.crear(solicitud(manana(), "19:00"), carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("maximo permitido es 3");
        }

        @Test
        @DisplayName("RN-06: justo por debajo del tope si permite reservar")
        void justoPorDebajoDelTope() {
            escenarioFavorable();
            when(reservaRepository.contarActivas(eq(ID_CARLOS), any(), any())).thenReturn(2L);

            assertThat(servicio.crear(solicitud(manana(), "19:00"), carlos)).isNotNull();
        }

        @Test
        @DisplayName("RN-06: el tope es configurable")
        void topeConfigurable() {
            servicio = new ReservaService(reservaRepository, estadoRepository, canchasClient,
                    new ReservasProperties(5, 30));
            escenarioFavorable();
            when(reservaRepository.contarActivas(eq(ID_CARLOS), any(), any())).thenReturn(4L);

            assertThat(servicio.crear(solicitud(manana(), "19:00"), carlos)).isNotNull();
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("cancelar una reserva")
    class Cancelar {

        @Test
        @DisplayName("RN-03: el dueno cancela y la reserva pasa a CANCELADA")
        void elDuenoCancela() {
            escenarioFavorable();
            Reserva reserva = reservaDe(ID_CARLOS, "carlos@mail.com", manana(), "19:00", CONFIRMADA);
            when(reservaRepository.findById(100L)).thenReturn(Optional.of(reserva));

            ReservaResponse respuesta = servicio.cancelar(100L, new CancelarReservaRequest(null), carlos);

            assertThat(respuesta.estado()).isEqualTo(EstadoReserva.CANCELADA);
            assertThat(respuesta.canceladaPor()).isEqualTo("carlos@mail.com");
            assertThat(respuesta.motivoCancelacion()).isEqualTo("Cancelada por el usuario");
            assertThat(respuesta.cancelable()).isFalse();
            assertThat(reserva.getFechaCancelacion()).isNotNull();
        }

        @Test
        @DisplayName("RN-03: un usuario final no puede cancelar la reserva de otro")
        void otroUsuarioNoPuede() {
            Reserva reserva = reservaDe(ID_CARLOS, "carlos@mail.com", manana(), "19:00", CONFIRMADA);
            when(reservaRepository.findById(100L)).thenReturn(Optional.of(reserva));

            assertThatThrownBy(() -> servicio.cancelar(100L, null, maria))
                    .isInstanceOf(OperacionNoPermitidaException.class)
                    .hasMessageContaining("sus propias reservas");
            assertThat(reserva.getEstado()).isEqualTo(CONFIRMADA);
        }

        @Test
        @DisplayName("RN-03: el administrador cancela cualquier reserva y queda registrado quien lo hizo")
        void elAdministradorCancela() {
            escenarioFavorable();
            Reserva reserva = reservaDe(ID_CARLOS, "carlos@mail.com", manana(), "19:00", CONFIRMADA);
            when(reservaRepository.findById(100L)).thenReturn(Optional.of(reserva));

            ReservaResponse respuesta = servicio.cancelar(
                    100L, new CancelarReservaRequest("Mantenimiento imprevisto"), administrador);

            assertThat(respuesta.estado()).isEqualTo(EstadoReserva.CANCELADA);
            assertThat(respuesta.canceladaPor()).isEqualTo("admin@canchas.com");
            assertThat(respuesta.motivoCancelacion()).isEqualTo("Mantenimiento imprevisto");
        }

        @Test
        @DisplayName("RN-04: no se cancela una reserva cuyo horario ya comenzo")
        void reservaYaIniciada() {
            Reserva reserva = reservaDe(ID_CARLOS, "carlos@mail.com",
                    LocalDate.now().minusDays(1), "19:00", CONFIRMADA);
            when(reservaRepository.findById(100L)).thenReturn(Optional.of(reserva));

            assertThatThrownBy(() -> servicio.cancelar(100L, null, carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("ya comenzo");
        }

        @Test
        @DisplayName("una reserva ya cancelada no se cancela dos veces")
        void doblecancelacion() {
            Reserva reserva = reservaDe(ID_CARLOS, "carlos@mail.com", manana(), "19:00", CANCELADA);
            when(reservaRepository.findById(100L)).thenReturn(Optional.of(reserva));

            assertThatThrownBy(() -> servicio.cancelar(100L, null, carlos))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("CANCELADA");
        }

        @Test
        @DisplayName("una reserva inexistente devuelve recurso no encontrado")
        void reservaInexistente() {
            when(reservaRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.cancelar(999L, null, carlos))
                    .isInstanceOf(RecursoNoEncontradoException.class);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("consultas")
    class Consultas {

        @Test
        @DisplayName("el campo cancelable resume RN-03 y RN-04 para el frontend")
        void marcaLoQueEsCancelable() {
            when(reservaRepository.findByUsuarioIdOrderByFechaDescHoraInicioDesc(ID_CARLOS))
                    .thenReturn(List.of(
                            reservaDe(ID_CARLOS, "carlos@mail.com", manana(), "19:00", CONFIRMADA),
                            reservaDe(ID_CARLOS, "carlos@mail.com", LocalDate.now().minusDays(2),
                                    "19:00", FINALIZADA),
                            reservaDe(ID_CARLOS, "carlos@mail.com", manana(), "20:00", CANCELADA)));

            List<ReservaResponse> reservas = servicio.misReservas(carlos);

            assertThat(reservas).extracting(ReservaResponse::cancelable)
                    .containsExactly(true, false, false);
        }

        @Test
        @DisplayName("un usuario final no puede consultar la reserva de otro")
        void consultaAjena() {
            when(reservaRepository.findById(100L)).thenReturn(
                    Optional.of(reservaDe(ID_MARIA, "maria@mail.com", manana(), "19:00", CONFIRMADA)));

            assertThatThrownBy(() -> servicio.obtener(100L, carlos))
                    .isInstanceOf(OperacionNoPermitidaException.class);
        }

        @Test
        @DisplayName("el administrador si puede consultar cualquier reserva")
        void consultaDelAdministrador() {
            when(reservaRepository.findById(100L)).thenReturn(
                    Optional.of(reservaDe(ID_MARIA, "maria@mail.com", manana(), "19:00", CONFIRMADA)));

            assertThat(servicio.obtener(100L, administrador).usuarioEmail()).isEqualTo("maria@mail.com");
        }

        @Test
        @DisplayName("el listado global filtra por cancha y por estado")
        void filtraElListadoGlobal() {
            Reserva enPadel1 = reservaDe(ID_CARLOS, "carlos@mail.com", manana(), "19:00", CONFIRMADA);
            Reserva enOtraCancha = reservaDe(ID_MARIA, "maria@mail.com", manana(), "19:00", CONFIRMADA);
            enOtraCancha.setCanchaId(2L);
            Reserva cancelada = reservaDe(ID_CARLOS, "carlos@mail.com", manana(), "20:00", CANCELADA);

            when(reservaRepository.findByFechaBetweenOrderByFechaDescHoraInicioDesc(any(), any()))
                    .thenReturn(List.of(enPadel1, enOtraCancha, cancelada));

            assertThat(servicio.listar(manana(), manana(), 1L, null, administrador)).hasSize(2);
            assertThat(servicio.listar(manana(), manana(), null, "CONFIRMADA", administrador)).hasSize(2);
            assertThat(servicio.listar(manana(), manana(), 1L, "CANCELADA", administrador)).hasSize(1);
            assertThat(servicio.listar(manana(), manana(), null, null, administrador)).hasSize(3);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("RN-08: finalizacion automatica")
    class Finalizacion {

        @Test
        @DisplayName("delega en la actualizacion masiva y devuelve cuantas filas cambiaron")
        void finalizaLasVencidas() {
            when(reservaRepository.finalizarVencidas(any(), any())).thenReturn(7);

            assertThat(servicio.finalizarVencidas()).isEqualTo(7);
            verify(reservaRepository).finalizarVencidas(any(LocalDate.class), any(LocalTime.class));
        }

        @Test
        @DisplayName("es idempotente: sin reservas vencidas no cambia nada")
        void sinVencidas() {
            when(reservaRepository.finalizarVencidas(any(), any())).thenReturn(0);

            assertThat(servicio.finalizarVencidas()).isZero();
        }
    }

    // =====================================================================
    @Test
    @DisplayName("si falta el catalogo de estados, el fallo es explicito y no un NullPointerException")
    void catalogoDeEstadosVacio() {
        when(canchasClient.obtenerCancha(1L)).thenReturn(PADEL_1);
        when(canchasClient.obtenerBloqueos(eq(1L), any())).thenReturn(List.of());
        when(reservaRepository.contarActivas(eq(ID_CARLOS), any(), any())).thenReturn(0L);
        when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), anyLong())).thenReturn(List.of());
        when(estadoRepository.findById(EstadoReserva.ID_CONFIRMADA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.crear(solicitud(manana(), "19:00"), carlos))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("estado_reserva");
    }
}
