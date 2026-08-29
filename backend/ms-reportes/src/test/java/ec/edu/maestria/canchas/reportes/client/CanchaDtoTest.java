package ec.edu.maestria.canchas.reportes.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Minutos ofertados por dia: es el DENOMINADOR del porcentaje de ocupacion.
 *
 * <p>Un error aqui desplaza todos los indicadores del tablero, asi que se
 * comprueba con casos calculables a mano.</p>
 */
@DisplayName("CanchaDto.minutosReservablesPorDia")
class CanchaDtoTest {

    private static CanchaDto cancha(String apertura, String cierre, Integer duracion, boolean activa) {
        return new CanchaDto(1L, "Cancha", "PADEL", "Padel",
                LocalTime.parse(apertura), LocalTime.parse(cierre), duracion, null, activa);
    }

    @ParameterizedTest(name = "de {0} a {1} en bloques de {2} min oferta {3} min")
    @CsvSource({
            "07:00, 22:00,  60, 900",   // 15 bloques exactos
            "08:00, 21:00,  60, 780",   // 13 bloques exactos
            "09:00, 22:00,  60, 780",   // 13 bloques exactos
            "07:00, 22:00,  30, 900",   // 30 bloques exactos
            "07:00, 22:00,  90, 900",   // 10 bloques exactos (900 / 90 = 10)
            "07:00, 22:00, 120, 840",   // 7 bloques: sobran 60 min que no se ofertan
    })
    void calculaLosMinutosOfertados(String apertura, String cierre, int duracion, long esperados) {
        assertThat(cancha(apertura, cierre, duracion, true).minutosReservablesPorDia())
                .isEqualTo(esperados);
    }

    @Test
    @DisplayName("solo cuenta los bloques completos: el resto del horario no es reservable")
    void ignoraElRestoIncompleto() {
        // De 07:00 a 22:00 hay 900 minutos de ventana bruta, pero con bloques de
        // 120 min solo caben 7 completos (840) y sobran 60 minutos. Usar la
        // ventana bruta inflaria el denominador y el porcentaje dejaria de
        // coincidir con los bloques que realmente ofrece la grilla.
        CanchaDto conResto = cancha("07:00", "22:00", 120, true);

        assertThat(conResto.minutosReservablesPorDia()).isEqualTo(840).isNotEqualTo(900);
    }

    @Test
    @DisplayName("un horario mas corto que un bloque no oferta nada")
    void horarioInsuficiente() {
        assertThat(cancha("07:00", "07:45", 60, true).minutosReservablesPorDia()).isZero();
    }

    @Test
    @DisplayName("una duracion nula o invalida devuelve cero en lugar de dividir por cero")
    void duracionInvalida() {
        assertThat(cancha("07:00", "22:00", null, true).minutosReservablesPorDia()).isZero();
        assertThat(cancha("07:00", "22:00", 0, true).minutosReservablesPorDia()).isZero();
    }
}
