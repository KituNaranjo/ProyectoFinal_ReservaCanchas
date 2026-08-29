package ec.edu.maestria.canchas.canchas.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Solape entre un bloqueo de mantenimiento y un bloque horario.
 *
 * <p>Los limites importan: un bloqueo de 14:00 a 17:00 debe afectar al bloque
 * de 16:00-17:00 pero no al de 17:00-18:00, porque los intervalos son
 * semiabiertos [inicio, fin).</p>
 */
@DisplayName("BloqueoMantenimiento.seSolapaCon")
class BloqueoMantenimientoTest {

    private static BloqueoMantenimiento bloqueo(String inicio, String fin) {
        BloqueoMantenimiento bloqueo = new BloqueoMantenimiento();
        bloqueo.setHoraInicio(LocalTime.parse(inicio));
        bloqueo.setHoraFin(LocalTime.parse(fin));
        bloqueo.setMotivo("Mantenimiento");
        return bloqueo;
    }

    @ParameterizedTest(name = "bloqueo 14:00-17:00 vs bloque {0}-{1} => solapa={2}")
    @CsvSource({
            "13:00, 14:00, false",   // termina justo cuando empieza el bloqueo
            "14:00, 15:00, true",    // empieza justo con el bloqueo
            "15:00, 16:00, true",    // contenido por completo
            "16:00, 17:00, true",    // termina justo con el bloqueo
            "17:00, 18:00, false",   // empieza justo cuando acaba el bloqueo
            "13:30, 14:30, true",    // solape parcial por la izquierda
            "16:30, 17:30, true",    // solape parcial por la derecha
            "12:00, 13:00, false",   // muy anterior
            "18:00, 19:00, false",   // muy posterior
            "13:00, 18:00, true",    // contiene al bloqueo entero
    })
    void detectaElSolape(String inicio, String fin, boolean esperado) {
        assertThat(bloqueo("14:00", "17:00")
                .seSolapaCon(LocalTime.parse(inicio), LocalTime.parse(fin)))
                .isEqualTo(esperado);
    }

    @Test
    @DisplayName("un bloqueo de una hora afecta exactamente a un bloque de la grilla")
    void bloqueoDeUnaHora() {
        BloqueoMantenimiento corto = bloqueo("19:00", "20:00");

        assertThat(corto.seSolapaCon(LocalTime.of(18, 0), LocalTime.of(19, 0))).isFalse();
        assertThat(corto.seSolapaCon(LocalTime.of(19, 0), LocalTime.of(20, 0))).isTrue();
        assertThat(corto.seSolapaCon(LocalTime.of(20, 0), LocalTime.of(21, 0))).isFalse();
    }
}
