package ec.edu.maestria.canchas.reservas.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Reglas que la entidad Reserva resuelve por si misma, sin depender del
 * servicio: son las que responden "de quien es" y "cuando ocurre".
 */
@DisplayName("Reserva (RN-03, RN-08)")
class ReservaTest {

    private static final long DUENO = 2L;
    private static final long OTRO_USUARIO = 3L;

    private static EstadoReserva estado(long id, String codigo) {
        EstadoReserva estado = new EstadoReserva();
        estado.setId(id);
        estado.setCodigo(codigo);
        estado.setDescripcion(codigo);
        return estado;
    }

    private static Reserva reserva(LocalDate fecha, String horaInicio, EstadoReserva estado) {
        Reserva reserva = new Reserva();
        reserva.setCanchaId(1L);
        reserva.setCanchaNombre("Padel 1");
        reserva.setDeporteCodigo("PADEL");
        reserva.setUsuarioId(DUENO);
        reserva.setUsuarioEmail("carlos@mail.com");
        reserva.setFecha(fecha);
        reserva.setHoraInicio(LocalTime.parse(horaInicio));
        reserva.setHoraFin(LocalTime.parse(horaInicio).plusHours(1));
        reserva.setEstado(estado);
        return reserva;
    }

    @Test
    @DisplayName("RN-03: el dueno puede cancelar su reserva")
    void elDuenoPuedeCancelar() {
        Reserva reserva = reserva(LocalDate.now().plusDays(1), "19:00",
                estado(EstadoReserva.ID_CONFIRMADA, EstadoReserva.CONFIRMADA));

        assertThat(reserva.puedeSerCanceladaPor(DUENO, false)).isTrue();
    }

    @Test
    @DisplayName("RN-03: otro usuario final NO puede cancelar una reserva ajena")
    void otroUsuarioNoPuedeCancelar() {
        Reserva reserva = reserva(LocalDate.now().plusDays(1), "19:00",
                estado(EstadoReserva.ID_CONFIRMADA, EstadoReserva.CONFIRMADA));

        assertThat(reserva.puedeSerCanceladaPor(OTRO_USUARIO, false)).isFalse();
    }

    @Test
    @DisplayName("RN-03: el administrador puede cancelar cualquier reserva")
    void elAdministradorPuedeCancelarTodo() {
        Reserva reserva = reserva(LocalDate.now().plusDays(1), "19:00",
                estado(EstadoReserva.ID_CONFIRMADA, EstadoReserva.CONFIRMADA));

        assertThat(reserva.puedeSerCanceladaPor(OTRO_USUARIO, true)).isTrue();
    }

    @Test
    @DisplayName("RN-08: solo el estado CONFIRMADA cuenta como reserva vigente")
    void estaConfirmada() {
        LocalDate manana = LocalDate.now().plusDays(1);

        assertThat(reserva(manana, "19:00",
                estado(EstadoReserva.ID_CONFIRMADA, EstadoReserva.CONFIRMADA)).estaConfirmada()).isTrue();
        assertThat(reserva(manana, "19:00",
                estado(EstadoReserva.ID_CANCELADA, EstadoReserva.CANCELADA)).estaConfirmada()).isFalse();
        assertThat(reserva(manana, "19:00",
                estado(EstadoReserva.ID_FINALIZADA, EstadoReserva.FINALIZADA)).estaConfirmada()).isFalse();
    }

    @Test
    @DisplayName("inicio() y fin() combinan la fecha con la hora del bloque")
    void instantesDelBloque() {
        Reserva reserva = reserva(LocalDate.of(2026, 9, 1), "19:00",
                estado(EstadoReserva.ID_CONFIRMADA, EstadoReserva.CONFIRMADA));

        assertThat(reserva.inicio()).isEqualTo(LocalDateTime.of(2026, 9, 1, 19, 0));
        assertThat(reserva.fin()).isEqualTo(LocalDateTime.of(2026, 9, 1, 20, 0));
    }
}
