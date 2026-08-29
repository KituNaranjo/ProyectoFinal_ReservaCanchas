package ec.edu.maestria.canchas.reservas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Construccion de la grilla de disponibilidad.
 *
 * <p>Lo que se verifica aqui es sobre todo la PRIORIDAD entre estados: un
 * mismo bloque puede cumplir varias condiciones a la vez y el orden en que se
 * evaluan determina lo que ve el usuario.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DisponibilidadService")
class DisponibilidadServiceTest {

    private static final long ID_CARLOS = 2L;
    private static final long ID_MARIA = 3L;

    @Mock private CanchasClient canchasClient;
    @Mock private ReservaRepository reservaRepository;

    private DisponibilidadService servicio;

    private final UsuarioAutenticado carlos =
            new UsuarioAutenticado(ID_CARLOS, "carlos@mail.com", "Carlos Vera", "USUARIO_FINAL");
    private final UsuarioAutenticado maria =
            new UsuarioAutenticado(ID_MARIA, "maria@mail.com", "Maria Suarez", "USUARIO_FINAL");
    private final UsuarioAutenticado administrador =
            new UsuarioAutenticado(1L, "admin@canchas.com", "Administrador", "ADMINISTRADOR");

    private static final CanchaDto PADEL_1 = new CanchaDto(
            1L, "Padel 1 - Cristal", "PADEL", "Padel",
            LocalTime.of(7, 0), LocalTime.of(22, 0), 60, "Bloque A", true);

    private static LocalDate manana() {
        return LocalDate.now().plusDays(1);
    }

    private static EstadoReserva confirmada() {
        EstadoReserva estado = new EstadoReserva();
        estado.setId(EstadoReserva.ID_CONFIRMADA);
        estado.setCodigo(EstadoReserva.CONFIRMADA);
        estado.setDescripcion(EstadoReserva.CONFIRMADA);
        return estado;
    }

    private static Reserva reserva(long id, Long usuarioId, String email, LocalDate fecha, String hora) {
        Reserva reserva = new Reserva();
        reserva.setId(id);
        reserva.setCanchaId(1L);
        reserva.setCanchaNombre("Padel 1 - Cristal");
        reserva.setDeporteCodigo("PADEL");
        reserva.setUsuarioId(usuarioId);
        reserva.setUsuarioEmail(email);
        reserva.setFecha(fecha);
        reserva.setHoraInicio(LocalTime.parse(hora));
        reserva.setHoraFin(LocalTime.parse(hora).plusHours(1));
        reserva.setEstado(confirmada());
        return reserva;
    }

    private static BloqueHorarioResponse bloqueDe(DisponibilidadResponse grilla, String hora) {
        return grilla.bloques().stream()
                .filter(b -> b.horaInicio().equals(LocalTime.parse(hora)))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No existe el bloque de las " + hora));
    }

    @BeforeEach
    void prepararServicio() {
        servicio = new DisponibilidadService(canchasClient, reservaRepository);
        lenient().when(canchasClient.obtenerCancha(1L)).thenReturn(PADEL_1);
        lenient().when(canchasClient.obtenerBloqueos(eq(1L), any())).thenReturn(List.of());
        lenient().when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA))).thenReturn(List.of());
    }

    @Test
    @DisplayName("una cancha libre en una fecha futura ofrece todos sus bloques")
    void todoDisponible() {
        DisponibilidadResponse grilla = servicio.consultar(1L, manana(), carlos);

        assertThat(grilla.bloques()).hasSize(15);
        assertThat(grilla.bloquesDisponibles()).isEqualTo(15);
        assertThat(grilla.bloques()).allSatisfy(b ->
                assertThat(b.estado()).isEqualTo(EstadoBloque.DISPONIBLE));
        assertThat(grilla.canchaNombre()).isEqualTo("Padel 1 - Cristal");
        assertThat(grilla.horaApertura()).isEqualTo(LocalTime.of(7, 0));
        assertThat(grilla.duracionBloqueMinutos()).isEqualTo(60);
    }

    @Test
    @DisplayName("un bloque con reserva confirmada aparece como OCUPADO")
    void bloqueOcupado() {
        when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA)))
                .thenReturn(List.of(reserva(50L, ID_MARIA, "maria@mail.com", manana(), "19:00")));

        DisponibilidadResponse grilla = servicio.consultar(1L, manana(), carlos);

        assertThat(bloqueDe(grilla, "19:00").estado()).isEqualTo(EstadoBloque.OCUPADO);
        assertThat(bloqueDe(grilla, "20:00").estado()).isEqualTo(EstadoBloque.DISPONIBLE);
        assertThat(grilla.bloquesDisponibles()).isEqualTo(14);
    }

    @Test
    @DisplayName("solo se consultan las reservas CONFIRMADAS: una cancelada no ocupa el bloque (RN-05)")
    void soloCuentanLasConfirmadas() {
        servicio.consultar(1L, manana(), carlos);

        verify(reservaRepository).findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                1L, manana(), EstadoReserva.ID_CONFIRMADA);
    }

    @Test
    @DisplayName("el dueno ve el identificador de su reserva y la marca esMia")
    void detalleParaElDueno() {
        when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA)))
                .thenReturn(List.of(reserva(50L, ID_CARLOS, "carlos@mail.com", manana(), "19:00")));

        BloqueHorarioResponse bloque = bloqueDe(servicio.consultar(1L, manana(), carlos), "19:00");

        assertThat(bloque.esMia()).isTrue();
        assertThat(bloque.reservaId()).isEqualTo(50L);
        assertThat(bloque.detalle()).contains("carlos@mail.com");
    }

    @Test
    @DisplayName("otro usuario final no ve de quien es la reserva ni su identificador")
    void detalleOcultoParaTerceros() {
        when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA)))
                .thenReturn(List.of(reserva(50L, ID_MARIA, "maria@mail.com", manana(), "19:00")));

        BloqueHorarioResponse bloque = bloqueDe(servicio.consultar(1L, manana(), carlos), "19:00");

        assertThat(bloque.esMia()).isFalse();
        assertThat(bloque.reservaId()).isNull();
        assertThat(bloque.detalle()).isEqualTo("Reservado");
        assertThat(bloque.detalle()).doesNotContain("maria@mail.com");
    }

    @Test
    @DisplayName("el administrador si ve de quien es cada reserva")
    void detalleParaElAdministrador() {
        when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA)))
                .thenReturn(List.of(reserva(50L, ID_MARIA, "maria@mail.com", manana(), "19:00")));

        BloqueHorarioResponse bloque = bloqueDe(servicio.consultar(1L, manana(), administrador), "19:00");

        assertThat(bloque.reservaId()).isEqualTo(50L);
        assertThat(bloque.detalle()).contains("maria@mail.com");
        assertThat(bloque.esMia()).isFalse();
    }

    @Test
    @DisplayName("un mantenimiento marca como BLOQUEADO todos los bloques que cubre")
    void bloquesEnMantenimiento() {
        when(canchasClient.obtenerBloqueos(eq(1L), any())).thenReturn(List.of(
                new BloqueoDto(1L, 1L, manana(), LocalTime.of(14, 0), LocalTime.of(17, 0),
                        "Reacondicionamiento")));

        DisponibilidadResponse grilla = servicio.consultar(1L, manana(), carlos);

        assertThat(bloqueDe(grilla, "14:00").estado()).isEqualTo(EstadoBloque.BLOQUEADO);
        assertThat(bloqueDe(grilla, "15:00").estado()).isEqualTo(EstadoBloque.BLOQUEADO);
        assertThat(bloqueDe(grilla, "16:00").estado()).isEqualTo(EstadoBloque.BLOQUEADO);
        assertThat(bloqueDe(grilla, "13:00").estado()).isEqualTo(EstadoBloque.DISPONIBLE);
        assertThat(bloqueDe(grilla, "17:00").estado()).isEqualTo(EstadoBloque.DISPONIBLE);
        assertThat(bloqueDe(grilla, "14:00").detalle()).contains("Reacondicionamiento");
        assertThat(grilla.bloquesDisponibles()).isEqualTo(12);
    }

    @Test
    @DisplayName("una reserva confirmada tiene prioridad sobre un mantenimiento posterior")
    void laReservaMandaSobreElMantenimiento() {
        // Si se programa un mantenimiento sobre un bloque ya reservado, el
        // usuario debe seguir viendo su reserva; el administrador decide si la
        // cancela desde la pantalla de reservas.
        when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA)))
                .thenReturn(List.of(reserva(50L, ID_CARLOS, "carlos@mail.com", manana(), "15:00")));
        when(canchasClient.obtenerBloqueos(eq(1L), any())).thenReturn(List.of(
                new BloqueoDto(1L, 1L, manana(), LocalTime.of(14, 0), LocalTime.of(17, 0), "Mantenimiento")));

        DisponibilidadResponse grilla = servicio.consultar(1L, manana(), carlos);

        assertThat(bloqueDe(grilla, "15:00").estado()).isEqualTo(EstadoBloque.OCUPADO);
        assertThat(bloqueDe(grilla, "15:00").esMia()).isTrue();
        assertThat(bloqueDe(grilla, "14:00").estado()).isEqualTo(EstadoBloque.BLOQUEADO);
    }

    @Test
    @DisplayName("en una cancha inactiva ningun bloque es reservable")
    void canchaInactiva() {
        CanchaDto inactiva = new CanchaDto(1L, "Padel 3 - En obra", "PADEL", "Padel",
                LocalTime.of(7, 0), LocalTime.of(22, 0), 60, null, false);
        when(canchasClient.obtenerCancha(1L)).thenReturn(inactiva);

        DisponibilidadResponse grilla = servicio.consultar(1L, manana(), carlos);

        assertThat(grilla.bloquesDisponibles()).isZero();
        assertThat(grilla.bloques()).allSatisfy(b -> {
            assertThat(b.estado()).isEqualTo(EstadoBloque.NO_DISPONIBLE);
            assertThat(b.detalle()).isEqualTo("Cancha inactiva");
        });
    }

    @Test
    @DisplayName("en una cancha inactiva no se consultan siquiera los bloqueos de mantenimiento")
    void canchaInactivaNoConsultaBloqueos() {
        CanchaDto inactiva = new CanchaDto(1L, "Padel 3 - En obra", "PADEL", "Padel",
                LocalTime.of(7, 0), LocalTime.of(22, 0), 60, null, false);
        when(canchasClient.obtenerCancha(1L)).thenReturn(inactiva);

        servicio.consultar(1L, manana(), carlos);

        verify(canchasClient, org.mockito.Mockito.never()).obtenerBloqueos(any(), any());
    }

    @Test
    @DisplayName("en una fecha pasada todos los bloques figuran como ya transcurridos")
    void fechaPasada() {
        LocalDate ayer = LocalDate.now().minusDays(1);

        DisponibilidadResponse grilla = servicio.consultar(1L, ayer, carlos);

        assertThat(grilla.bloquesDisponibles()).isZero();
        assertThat(grilla.bloques()).allSatisfy(b -> {
            assertThat(b.estado()).isEqualTo(EstadoBloque.NO_DISPONIBLE);
            assertThat(b.detalle()).isEqualTo("Horario ya transcurrido");
        });
    }

    @Test
    @DisplayName("la consulta de otro usuario no altera la grilla, solo el detalle visible")
    void mismaGrillaDistintoDetalle() {
        when(reservaRepository.findByCanchaIdAndFechaAndEstado_IdOrderByHoraInicioAsc(
                eq(1L), any(), eq(EstadoReserva.ID_CONFIRMADA)))
                .thenReturn(List.of(reserva(50L, ID_CARLOS, "carlos@mail.com", manana(), "19:00")));

        DisponibilidadResponse vistaCarlos = servicio.consultar(1L, manana(), carlos);
        DisponibilidadResponse vistaMaria = servicio.consultar(1L, manana(), maria);

        assertThat(vistaCarlos.bloquesDisponibles()).isEqualTo(vistaMaria.bloquesDisponibles());
        assertThat(bloqueDe(vistaCarlos, "19:00").esMia()).isTrue();
        assertThat(bloqueDe(vistaMaria, "19:00").esMia()).isFalse();
    }
}
