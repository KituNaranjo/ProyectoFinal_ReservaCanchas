package ec.edu.maestria.canchas.reservas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import ec.edu.maestria.canchas.reservas.domain.EstadoReserva;
import ec.edu.maestria.canchas.reservas.domain.Reserva;
import ec.edu.maestria.canchas.reservas.dto.ResumenCancha;
import ec.edu.maestria.canchas.reservas.dto.ResumenReservasResponse;
import ec.edu.maestria.canchas.reservas.repository.ReservaRepository;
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
 * Agregacion que ms-reservas publica para ms-reportes.
 *
 * <p>Es el punto donde una suma mal hecha se propagaria a todos los
 * indicadores del tablero, asi que se comprueban los totales con datos
 * construidos a mano y resultados calculables a mano.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ResumenService")
class ResumenServiceTest {

    @Mock private ReservaRepository reservaRepository;

    private ResumenService servicio;

    private static final LocalDate DIA_1 = LocalDate.of(2026, 8, 1);
    private static final LocalDate DIA_2 = LocalDate.of(2026, 8, 2);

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

    private static Reserva reserva(long canchaId, String cancha, String deporte, LocalDate fecha,
                                   String inicio, String fin, EstadoReserva estado) {
        Reserva reserva = new Reserva();
        reserva.setCanchaId(canchaId);
        reserva.setCanchaNombre(cancha);
        reserva.setDeporteCodigo(deporte);
        reserva.setUsuarioId(2L);
        reserva.setUsuarioEmail("carlos@mail.com");
        reserva.setFecha(fecha);
        reserva.setHoraInicio(LocalTime.parse(inicio));
        reserva.setHoraFin(LocalTime.parse(fin));
        reserva.setEstado(estado);
        return reserva;
    }

    @BeforeEach
    void prepararServicio() {
        servicio = new ResumenService(reservaRepository);
    }

    private void datos(List<Reserva> reservas) {
        when(reservaRepository.findByFechaBetweenOrderByFechaDescHoraInicioDesc(any(), any()))
                .thenReturn(reservas);
    }

    @Test
    @DisplayName("sin reservas devuelve un resumen vacio, no un fallo")
    void periodoSinDatos() {
        datos(List.of());

        ResumenReservasResponse resumen = servicio.resumen(DIA_1, DIA_2);

        assertThat(resumen.totalReservas()).isZero();
        assertThat(resumen.totalCanceladas()).isZero();
        assertThat(resumen.totalMinutosReservados()).isZero();
        assertThat(resumen.porCancha()).isEmpty();
        assertThat(resumen.porDia()).isEmpty();
        assertThat(resumen.desde()).isEqualTo(DIA_1);
        assertThat(resumen.hasta()).isEqualTo(DIA_2);
    }

    @Test
    @DisplayName("las confirmadas y las finalizadas suman como reservas efectivas; las canceladas no")
    void reservasEfectivas() {
        datos(List.of(
                reserva(1L, "Padel 1", "PADEL", DIA_1, "19:00", "20:00", CONFIRMADA),
                reserva(1L, "Padel 1", "PADEL", DIA_1, "20:00", "21:00", FINALIZADA),
                reserva(1L, "Padel 1", "PADEL", DIA_1, "21:00", "22:00", CANCELADA)));

        ResumenReservasResponse resumen = servicio.resumen(DIA_1, DIA_2);

        assertThat(resumen.totalReservas()).isEqualTo(2);
        assertThat(resumen.totalCanceladas()).isEqualTo(1);

        ResumenCancha padel = resumen.porCancha().get(0);
        assertThat(padel.reservasVigentes()).isEqualTo(1);
        assertThat(padel.reservasFinalizadas()).isEqualTo(1);
        assertThat(padel.reservasCanceladas()).isEqualTo(1);
        assertThat(padel.reservasEfectivas()).isEqualTo(2);
    }

    @Test
    @DisplayName("una reserva cancelada no aporta minutos reservados")
    void minutosSoloDeLasEfectivas() {
        datos(List.of(
                reserva(1L, "Padel 1", "PADEL", DIA_1, "19:00", "20:00", CONFIRMADA),   // 60 min
                reserva(1L, "Padel 1", "PADEL", DIA_1, "20:00", "21:30", FINALIZADA),   // 90 min
                reserva(1L, "Padel 1", "PADEL", DIA_1, "07:00", "09:00", CANCELADA)));  // no cuenta

        ResumenReservasResponse resumen = servicio.resumen(DIA_1, DIA_2);

        assertThat(resumen.totalMinutosReservados()).isEqualTo(150);
        assertThat(resumen.porCancha().get(0).minutosReservados()).isEqualTo(150);
    }

    @Test
    @DisplayName("los bloques de duracion distinta se suman por su duracion real")
    void duracionesHeterogeneas() {
        datos(List.of(
                reserva(1L, "Padel 1", "PADEL", DIA_1, "19:00", "19:30", FINALIZADA),   //  30
                reserva(1L, "Padel 1", "PADEL", DIA_1, "20:00", "22:00", FINALIZADA))); // 120

        assertThat(servicio.resumen(DIA_1, DIA_2).totalMinutosReservados()).isEqualTo(150);
    }

    @Test
    @DisplayName("agrupa por cancha y ordena de mayor a menor demanda")
    void agrupaYOrdenaPorCancha() {
        datos(List.of(
                reserva(2L, "Padel 2", "PADEL", DIA_1, "19:00", "20:00", FINALIZADA),
                reserva(1L, "Padel 1", "PADEL", DIA_1, "19:00", "20:00", FINALIZADA),
                reserva(1L, "Padel 1", "PADEL", DIA_1, "20:00", "21:00", FINALIZADA),
                reserva(1L, "Padel 1", "PADEL", DIA_2, "19:00", "20:00", CONFIRMADA)));

        List<ResumenCancha> porCancha = servicio.resumen(DIA_1, DIA_2).porCancha();

        assertThat(porCancha).hasSize(2);
        assertThat(porCancha.get(0).canchaNombre()).isEqualTo("Padel 1");
        assertThat(porCancha.get(0).reservasEfectivas()).isEqualTo(3);
        assertThat(porCancha.get(1).canchaNombre()).isEqualTo("Padel 2");
        assertThat(porCancha.get(1).reservasEfectivas()).isEqualTo(1);
    }

    @Test
    @DisplayName("agrupa por dia en orden cronologico, separando reservas de cancelaciones")
    void agrupaPorDia() {
        datos(List.of(
                reserva(1L, "Padel 1", "PADEL", DIA_2, "19:00", "20:00", CONFIRMADA),
                reserva(1L, "Padel 1", "PADEL", DIA_1, "19:00", "20:00", FINALIZADA),
                reserva(1L, "Padel 1", "PADEL", DIA_1, "20:00", "21:00", FINALIZADA),
                reserva(2L, "Padel 2", "PADEL", DIA_1, "21:00", "22:00", CANCELADA)));

        var porDia = servicio.resumen(DIA_1, DIA_2).porDia();

        assertThat(porDia).hasSize(2);
        assertThat(porDia.get(0).fecha()).isEqualTo(DIA_1);
        assertThat(porDia.get(0).reservas()).isEqualTo(2);
        assertThat(porDia.get(0).cancelaciones()).isEqualTo(1);
        assertThat(porDia.get(1).fecha()).isEqualTo(DIA_2);
        assertThat(porDia.get(1).reservas()).isEqualTo(1);
        assertThat(porDia.get(1).cancelaciones()).isZero();
    }

    @Test
    @DisplayName("conserva el deporte de cada cancha para el desglose del tablero")
    void conservaElDeporte() {
        datos(List.of(
                reserva(1L, "Padel 1", "PADEL", DIA_1, "19:00", "20:00", FINALIZADA),
                reserva(5L, "Basquet", "BASQUET", DIA_1, "19:00", "20:00", FINALIZADA)));

        assertThat(servicio.resumen(DIA_1, DIA_2).porCancha())
                .extracting(ResumenCancha::deporteCodigo)
                .containsExactlyInAnyOrder("PADEL", "BASQUET");
    }

    @Test
    @DisplayName("los totales coinciden con la suma de los parciales por cancha")
    void totalesCoherentes() {
        datos(List.of(
                reserva(1L, "Padel 1", "PADEL", DIA_1, "19:00", "20:00", FINALIZADA),
                reserva(1L, "Padel 1", "PADEL", DIA_1, "20:00", "21:00", CANCELADA),
                reserva(2L, "Padel 2", "PADEL", DIA_2, "19:00", "20:00", CONFIRMADA),
                reserva(5L, "Basquet", "BASQUET", DIA_2, "19:00", "20:00", FINALIZADA)));

        ResumenReservasResponse resumen = servicio.resumen(DIA_1, DIA_2);

        assertThat(resumen.totalReservas()).isEqualTo(
                resumen.porCancha().stream().mapToLong(ResumenCancha::reservasEfectivas).sum());
        assertThat(resumen.totalCanceladas()).isEqualTo(
                resumen.porCancha().stream().mapToLong(ResumenCancha::reservasCanceladas).sum());
        assertThat(resumen.totalMinutosReservados()).isEqualTo(
                resumen.porCancha().stream().mapToLong(ResumenCancha::minutosReservados).sum());
    }
}
