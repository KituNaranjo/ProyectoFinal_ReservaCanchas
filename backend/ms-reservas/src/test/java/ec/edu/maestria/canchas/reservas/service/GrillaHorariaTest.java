package ec.edu.maestria.canchas.reservas.service;

import static org.assertj.core.api.Assertions.assertThat;

import ec.edu.maestria.canchas.reservas.client.CanchaDto;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * RN-01: la grilla de bloques reservables.
 *
 * <p>Es logica pura, sin Spring ni base de datos, y es la pieza de la que
 * dependen tanto la consulta de disponibilidad como la validacion de una
 * reserva nueva. Por eso se prueba de forma exhaustiva y aislada.</p>
 */
@DisplayName("GrillaHoraria (RN-01)")
class GrillaHorariaTest {

    private static CanchaDto cancha(String apertura, String cierre, int duracion) {
        return new CanchaDto(1L, "Cancha de prueba", "PADEL", "Padel",
                LocalTime.parse(apertura), LocalTime.parse(cierre), duracion, null, true);
    }

    @Nested
    @DisplayName("generacion de bloques")
    class Generacion {

        @Test
        @DisplayName("un horario de 07:00 a 22:00 en bloques de 60 min produce 15 bloques contiguos")
        void horarioCompleto() {
            List<GrillaHoraria.Bloque> bloques = GrillaHoraria.bloquesDe(cancha("07:00", "22:00", 60));

            assertThat(bloques).hasSize(15);
            assertThat(bloques.get(0).inicio()).isEqualTo(LocalTime.of(7, 0));
            assertThat(bloques.get(0).fin()).isEqualTo(LocalTime.of(8, 0));
            assertThat(bloques.get(14).inicio()).isEqualTo(LocalTime.of(21, 0));
            assertThat(bloques.get(14).fin()).isEqualTo(LocalTime.of(22, 0));

            // El fin de cada bloque debe ser exactamente el inicio del siguiente:
            // un hueco o un solape dejaria minutos imposibles de reservar.
            for (int i = 1; i < bloques.size(); i++) {
                assertThat(bloques.get(i).inicio()).isEqualTo(bloques.get(i - 1).fin());
            }
        }

        @ParameterizedTest(name = "de {0} a {1} en bloques de {2} min => {3} bloques")
        @CsvSource({
                "07:00, 22:00,  60, 15",
                "08:00, 21:00,  60, 13",
                "09:00, 22:00,  60, 13",
                "07:00, 22:00,  30, 30",
                "07:00, 22:00,  90, 10",
                "07:00, 22:00, 120,  7",
        })
        @DisplayName("el numero de bloques se ajusta al horario y a la duracion")
        void numeroDeBloques(String apertura, String cierre, int duracion, int esperados) {
            assertThat(GrillaHoraria.bloquesDe(cancha(apertura, cierre, duracion))).hasSize(esperados);
        }

        @Test
        @DisplayName("nunca se ofrece un bloque que exceda la hora de cierre")
        void noDesbordaElCierre() {
            // De 07:00 a 22:00 caben 7 bloques de 120 min (14 h) y sobran 60 min:
            // ese resto no puede convertirse en un bloque incompleto.
            List<GrillaHoraria.Bloque> bloques = GrillaHoraria.bloquesDe(cancha("07:00", "22:00", 120));

            assertThat(bloques).hasSize(7);
            assertThat(bloques.get(6).fin()).isEqualTo(LocalTime.of(21, 0));
            assertThat(bloques).allSatisfy(b ->
                    assertThat(b.fin()).isBeforeOrEqualTo(LocalTime.of(22, 0)));
        }

        @Test
        @DisplayName("un horario mas corto que un bloque no produce ninguno")
        void horarioInsuficiente() {
            assertThat(GrillaHoraria.bloquesDe(cancha("07:00", "07:45", 60))).isEmpty();
        }

        @Test
        @DisplayName("un horario que cierra a las 23:00 no da la vuelta al reloj")
        void sinDesbordeDeMedianoche() {
            // LocalTime.plusMinutes da la vuelta al reloj; si el calculo no se
            // hiciera en minutos desde medianoche, el ultimo bloque terminaria
            // en 00:00 y pareceria valido.
            List<GrillaHoraria.Bloque> bloques = GrillaHoraria.bloquesDe(cancha("22:00", "23:00", 60));

            assertThat(bloques).hasSize(1);
            assertThat(bloques.get(0).fin()).isEqualTo(LocalTime.of(23, 0));
        }

        @Test
        @DisplayName("una duracion invalida devuelve una grilla vacia en lugar de un bucle infinito")
        void duracionInvalida() {
            assertThat(GrillaHoraria.bloquesDe(LocalTime.of(7, 0), LocalTime.of(22, 0), 0)).isEmpty();
            assertThat(GrillaHoraria.bloquesDe(LocalTime.of(7, 0), LocalTime.of(22, 0), -30)).isEmpty();
        }
    }

    @Nested
    @DisplayName("validacion de la hora solicitada")
    class InicioDeBloque {

        private final CanchaDto padel = cancha("07:00", "22:00", 60);

        @ParameterizedTest(name = "{0} es un inicio de bloque valido")
        @ValueSource(strings = {"07:00", "08:00", "12:00", "20:00", "21:00"})
        void horasValidas(String hora) {
            assertThat(GrillaHoraria.esInicioDeBloque(padel, LocalTime.parse(hora))).isTrue();
        }

        @ParameterizedTest(name = "{0} NO es un inicio de bloque valido")
        @ValueSource(strings = {
                "07:30",   // desalineada con la grilla
                "19:45",   // desalineada con la grilla
                "06:00",   // anterior a la apertura
                "22:00",   // el bloque terminaria despues del cierre
                "23:00",   // posterior al cierre
        })
        void horasInvalidas(String hora) {
            assertThat(GrillaHoraria.esInicioDeBloque(padel, LocalTime.parse(hora))).isFalse();
        }

        @Test
        @DisplayName("con bloques de 30 min, las medias horas si son validas")
        void grillaDeMediaHora() {
            CanchaDto media = cancha("07:00", "22:00", 30);

            assertThat(GrillaHoraria.esInicioDeBloque(media, LocalTime.of(7, 30))).isTrue();
            assertThat(GrillaHoraria.esInicioDeBloque(media, LocalTime.of(7, 15))).isFalse();
        }

        @Test
        @DisplayName("la apertura desplaza la grilla: con apertura 08:30 el valido es 08:30, no 08:00")
        void aperturaDesplazada() {
            CanchaDto desplazada = cancha("08:30", "21:30", 60);

            assertThat(GrillaHoraria.esInicioDeBloque(desplazada, LocalTime.of(8, 30))).isTrue();
            assertThat(GrillaHoraria.esInicioDeBloque(desplazada, LocalTime.of(8, 0))).isFalse();
            assertThat(GrillaHoraria.esInicioDeBloque(desplazada, LocalTime.of(9, 0))).isFalse();
        }
    }

    @Nested
    @DisplayName("hora de fin del bloque")
    class FinDelBloque {

        @Test
        @DisplayName("el fin se calcula sumando la duracion configurada")
        void calculaElFin() {
            assertThat(GrillaHoraria.finDelBloque(cancha("07:00", "22:00", 60), LocalTime.of(19, 0)))
                    .isEqualTo(LocalTime.of(20, 0));
            assertThat(GrillaHoraria.finDelBloque(cancha("07:00", "22:00", 90), LocalTime.of(19, 0)))
                    .isEqualTo(LocalTime.of(20, 30));
            assertThat(GrillaHoraria.finDelBloque(cancha("07:00", "22:00", 30), LocalTime.of(19, 0)))
                    .isEqualTo(LocalTime.of(19, 30));
        }
    }
}
