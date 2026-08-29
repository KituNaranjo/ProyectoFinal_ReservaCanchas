package ec.edu.maestria.canchas.reportes.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.maestria.canchas.reportes.client.CanchaDto;
import ec.edu.maestria.canchas.reportes.client.OrigenDatosClient;
import ec.edu.maestria.canchas.reportes.client.ResumenReservasDto;
import ec.edu.maestria.canchas.reportes.client.ResumenReservasDto.ResumenCanchaDto;
import ec.edu.maestria.canchas.reportes.client.ResumenReservasDto.ResumenDiaDto;
import ec.edu.maestria.canchas.reportes.dto.CancelacionesResponse;
import ec.edu.maestria.canchas.reportes.dto.DemandaResponse;
import ec.edu.maestria.canchas.reportes.dto.OcupacionCancha;
import ec.edu.maestria.canchas.reportes.dto.OcupacionResponse;
import ec.edu.maestria.canchas.reportes.dto.ReservasPorPeriodoResponse;
import ec.edu.maestria.canchas.reportes.dto.TableroResponse;
import ec.edu.maestria.canchas.reportes.exception.ParametroInvalidoException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Calculo de los cuatro reportes basicos.
 *
 * <p>Los datos de entrada se eligen para que los resultados se puedan
 * comprobar con aritmetica mental, que es la unica forma honesta de validar
 * un indicador.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ReporteService")
class ReporteServiceTest {

    @Mock private OrigenDatosClient origen;

    private ReporteService servicio;

    private static final LocalDate DESDE = LocalDate.of(2026, 8, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 8, 2);   // 2 dias

    /** 07:00-22:00 en bloques de 60 min => 900 min ofertados al dia. */
    private static CanchaDto cancha(long id, String nombre, String deporte, boolean activa) {
        return new CanchaDto(id, nombre, deporte, deporte, LocalTime.of(7, 0), LocalTime.of(22, 0),
                60, null, activa);
    }

    private static ResumenCanchaDto agregado(long id, String nombre, String deporte,
                                             long vigentes, long finalizadas, long canceladas,
                                             long minutos) {
        return new ResumenCanchaDto(id, nombre, deporte, vigentes, finalizadas, canceladas, minutos);
    }

    @BeforeEach
    void prepararServicio() {
        servicio = new ReporteService(origen);
    }

    // =====================================================================
    @Nested
    @DisplayName("ocupacion")
    class Ocupacion {

        @Test
        @DisplayName("el porcentaje es horas reservadas sobre horas ofertadas en el periodo")
        void porcentajeDeOcupacion() {
            // 1 cancha x 900 min/dia x 2 dias = 1800 min ofertados = 30 h.
            // 450 min reservados = 7,5 h  =>  25 %.
            when(origen.listarCanchas()).thenReturn(List.of(cancha(1L, "Padel 1", "PADEL", true)));
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 5, 0, 450,
                    List.of(agregado(1L, "Padel 1", "PADEL", 2, 3, 0, 450)),
                    List.of()));

            OcupacionResponse ocupacion = servicio.ocupacion(DESDE, HASTA);

            assertThat(ocupacion.diasDelPeriodo()).isEqualTo(2);
            assertThat(ocupacion.horasDisponiblesTotales()).isEqualTo(30.0);
            assertThat(ocupacion.horasReservadasTotales()).isEqualTo(7.5);
            assertThat(ocupacion.porcentajeOcupacionGlobal()).isEqualTo(25.0);
            assertThat(ocupacion.canchas()).hasSize(1);
            assertThat(ocupacion.canchas().get(0).reservas()).isEqualTo(5);
        }

        @Test
        @DisplayName("una cancha sin reservas aparece con cero, no se omite del reporte")
        void canchaSinReservas() {
            when(origen.listarCanchas()).thenReturn(List.of(
                    cancha(1L, "Padel 1", "PADEL", true),
                    cancha(2L, "Padel 2", "PADEL", true)));
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 1, 0, 60,
                    List.of(agregado(1L, "Padel 1", "PADEL", 1, 0, 0, 60)),
                    List.of()));

            OcupacionResponse ocupacion = servicio.ocupacion(DESDE, HASTA);

            assertThat(ocupacion.canchas()).hasSize(2);
            OcupacionCancha vacia = ocupacion.canchas().stream()
                    .filter(c -> c.canchaId() == 2L).findFirst().orElseThrow();
            assertThat(vacia.reservas()).isZero();
            assertThat(vacia.horasReservadas()).isZero();
            assertThat(vacia.porcentajeOcupacion()).isZero();
            assertThat(vacia.horasDisponibles()).isEqualTo(30.0);
        }

        @Test
        @DisplayName("una cancha inactiva no oferta horas, aunque conserve su historico")
        void canchaInactiva() {
            when(origen.listarCanchas()).thenReturn(List.of(cancha(6L, "Padel 3 - En obra", "PADEL", false)));
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 2, 0, 120,
                    List.of(agregado(6L, "Padel 3 - En obra", "PADEL", 0, 2, 0, 120)),
                    List.of()));

            OcupacionCancha inactiva = servicio.ocupacion(DESDE, HASTA).canchas().get(0);

            assertThat(inactiva.activa()).isFalse();
            assertThat(inactiva.horasDisponibles()).isZero();
            assertThat(inactiva.reservas()).isEqualTo(2);
            // Sin horas ofertadas el porcentaje seria una division por cero.
            assertThat(inactiva.porcentajeOcupacion()).isZero();
        }

        @Test
        @DisplayName("sin canchas el reporte devuelve ceros en lugar de fallar")
        void catalogoVacio() {
            when(origen.listarCanchas()).thenReturn(List.of());
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 0, 0, 0, List.of(), List.of()));

            OcupacionResponse ocupacion = servicio.ocupacion(DESDE, HASTA);

            assertThat(ocupacion.canchas()).isEmpty();
            assertThat(ocupacion.porcentajeOcupacionGlobal()).isZero();
        }

        @Test
        @DisplayName("las canchas se ordenan de mayor a menor ocupacion")
        void ordenPorOcupacion() {
            when(origen.listarCanchas()).thenReturn(List.of(
                    cancha(1L, "Poco usada", "PADEL", true),
                    cancha(2L, "Muy usada", "PADEL", true)));
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 10, 0, 660,
                    List.of(agregado(1L, "Poco usada", "PADEL", 1, 0, 0, 60),
                            agregado(2L, "Muy usada", "PADEL", 9, 0, 0, 600)),
                    List.of()));

            assertThat(servicio.ocupacion(DESDE, HASTA).canchas())
                    .extracting(OcupacionCancha::canchaNombre)
                    .containsExactly("Muy usada", "Poco usada");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("reservas por periodo")
    class PorPeriodo {

        @Test
        @DisplayName("agrupa por deporte sumando todas las canchas de ese deporte")
        void agrupaPorDeporte() {
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 15, 0, 900,
                    List.of(agregado(1L, "Padel 1", "PADEL", 5, 0, 0, 300),
                            agregado(2L, "Padel 2", "PADEL", 4, 0, 0, 240),
                            agregado(3L, "Tenis 1", "TENIS", 6, 0, 0, 360)),
                    List.of()));

            List<ReservasPorPeriodoResponse.PuntoCategoria> porDeporte =
                    servicio.reservasPorPeriodo(DESDE, HASTA).porDeporte();

            assertThat(porDeporte).hasSize(2);
            assertThat(porDeporte.get(0).etiqueta()).isEqualTo("PADEL");
            assertThat(porDeporte.get(0).reservas()).isEqualTo(9);
            assertThat(porDeporte.get(1).etiqueta()).isEqualTo("TENIS");
            assertThat(porDeporte.get(1).reservas()).isEqualTo(6);
        }

        @Test
        @DisplayName("traslada la serie diaria tal como la publica ms-reservas")
        void serieDiaria() {
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 7, 2, 420,
                    List.of(),
                    List.of(new ResumenDiaDto(DESDE, 4, 1), new ResumenDiaDto(HASTA, 3, 1))));

            List<ReservasPorPeriodoResponse.PuntoSerie> porDia =
                    servicio.reservasPorPeriodo(DESDE, HASTA).porDia();

            assertThat(porDia).hasSize(2);
            assertThat(porDia.get(0).fecha()).isEqualTo(DESDE);
            assertThat(porDia.get(0).reservas()).isEqualTo(4);
            assertThat(porDia.get(0).cancelaciones()).isEqualTo(1);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("cancelaciones")
    class Cancelaciones {

        @Test
        @DisplayName("la tasa es cancelaciones sobre el total de reservas registradas")
        void tasaDeCancelacion() {
            // 8 efectivas + 2 canceladas = 10 registradas => 20 %.
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 8, 2, 480,
                    List.of(agregado(1L, "Padel 1", "PADEL", 8, 0, 2, 480)),
                    List.of()));

            CancelacionesResponse cancelaciones = servicio.cancelaciones(DESDE, HASTA);

            assertThat(cancelaciones.totalCancelaciones()).isEqualTo(2);
            assertThat(cancelaciones.totalReservasRegistradas()).isEqualTo(10);
            assertThat(cancelaciones.tasaCancelacion()).isEqualTo(20.0);
        }

        @Test
        @DisplayName("sin reservas registradas la tasa es cero, no una division por cero")
        void sinReservas() {
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 0, 0, 0, List.of(), List.of()));

            assertThat(servicio.cancelaciones(DESDE, HASTA).tasaCancelacion()).isZero();
        }

        @Test
        @DisplayName("solo se listan las canchas que efectivamente tuvieron cancelaciones")
        void omiteLasCanchasSinCancelaciones() {
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 10, 3, 600,
                    List.of(agregado(1L, "Con cancelaciones", "PADEL", 5, 0, 3, 300),
                            agregado(2L, "Sin cancelaciones", "PADEL", 5, 0, 0, 300)),
                    List.of()));

            assertThat(servicio.cancelaciones(DESDE, HASTA).porCancha())
                    .hasSize(1)
                    .allSatisfy(c -> assertThat(c.canchaNombre()).isEqualTo("Con cancelaciones"));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("demanda")
    class Demanda {

        private void catalogoDe(int cuantas) {
            List<CanchaDto> canchas = new java.util.ArrayList<>();
            List<ResumenCanchaDto> agregados = new java.util.ArrayList<>();
            for (int i = 1; i <= cuantas; i++) {
                canchas.add(cancha(i, "Cancha " + i, "PADEL", true));
                // La cancha 1 es la mas demandada, la ultima la que menos.
                long reservas = cuantas - i + 1L;
                agregados.add(agregado(i, "Cancha " + i, "PADEL", reservas, 0, 0, reservas * 60));
            }
            lenient().when(origen.listarCanchas()).thenReturn(canchas);
            lenient().when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 0, 0, 0, agregados, List.of()));
        }

        @Test
        @DisplayName("con 5 canchas activas devuelve un top 3 y una cola de 2, sin repetir ninguna")
        void rankingsSinSolape() {
            catalogoDe(5);

            DemandaResponse demanda = servicio.demanda(DESDE, HASTA);

            assertThat(demanda.mayorDemanda()).hasSize(3);
            assertThat(demanda.menorDemanda()).hasSize(2);

            Set<Long> arriba = demanda.mayorDemanda().stream()
                    .map(OcupacionCancha::canchaId).collect(Collectors.toSet());
            Set<Long> abajo = demanda.menorDemanda().stream()
                    .map(OcupacionCancha::canchaId).collect(Collectors.toSet());
            assertThat(arriba).doesNotContainAnyElementsOf(abajo);
        }

        @Test
        @DisplayName("ordena de mas a menos demandada en la cabecera y al reves en la cola")
        void ordenDeLosRankings() {
            catalogoDe(5);

            DemandaResponse demanda = servicio.demanda(DESDE, HASTA);

            assertThat(demanda.mayorDemanda()).extracting(OcupacionCancha::canchaNombre)
                    .containsExactly("Cancha 1", "Cancha 2", "Cancha 3");
            assertThat(demanda.menorDemanda()).extracting(OcupacionCancha::canchaNombre)
                    .containsExactly("Cancha 5", "Cancha 4");
        }

        @Test
        @DisplayName("con pocas canchas la cabecera no se come el catalogo entero")
        void catalogoPequeno() {
            catalogoDe(2);

            DemandaResponse demanda = servicio.demanda(DESDE, HASTA);

            assertThat(demanda.mayorDemanda()).hasSize(1);
            assertThat(demanda.menorDemanda()).hasSize(1);
            assertThat(demanda.mayorDemanda().get(0).canchaId())
                    .isNotEqualTo(demanda.menorDemanda().get(0).canchaId());
        }

        @Test
        @DisplayName("con una sola cancha no hay cola que mostrar")
        void unaSolaCancha() {
            catalogoDe(1);

            DemandaResponse demanda = servicio.demanda(DESDE, HASTA);

            assertThat(demanda.mayorDemanda()).hasSize(1);
            assertThat(demanda.menorDemanda()).isEmpty();
        }

        @Test
        @DisplayName("las canchas inactivas quedan fuera de los rankings")
        void excluyeInactivas() {
            when(origen.listarCanchas()).thenReturn(List.of(
                    cancha(1L, "Activa", "PADEL", true),
                    cancha(2L, "En obra", "PADEL", false)));
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 5, 0, 300,
                    List.of(agregado(1L, "Activa", "PADEL", 5, 0, 0, 300)),
                    List.of()));

            DemandaResponse demanda = servicio.demanda(DESDE, HASTA);

            assertThat(demanda.mayorDemanda()).extracting(OcupacionCancha::canchaNombre)
                    .containsExactly("Activa");
            assertThat(demanda.menorDemanda()).isEmpty();
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("tablero")
    class Tablero {

        @Test
        @DisplayName("compone los cuatro reportes con una sola lectura de cada origen")
        void unaLecturaPorOrigen() {
            // El tablero es el endpoint que consume mf-reportes: si repitiera
            // las llamadas remotas una vez por indicador, serian ocho.
            when(origen.listarCanchas()).thenReturn(List.of(cancha(1L, "Padel 1", "PADEL", true)));
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, HASTA, 5, 1, 300,
                    List.of(agregado(1L, "Padel 1", "PADEL", 5, 0, 1, 300)),
                    List.of(new ResumenDiaDto(DESDE, 5, 1))));

            TableroResponse tablero = servicio.tablero(DESDE, HASTA);

            verify(origen, times(1)).listarCanchas();
            verify(origen, times(1)).resumenDeReservas(DESDE, HASTA);

            assertThat(tablero.ocupacion()).isNotNull();
            assertThat(tablero.reservasPorPeriodo()).isNotNull();
            assertThat(tablero.cancelaciones()).isNotNull();
            assertThat(tablero.demanda()).isNotNull();
            assertThat(tablero.desde()).isEqualTo(DESDE);
            assertThat(tablero.hasta()).isEqualTo(HASTA);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("validacion del rango de fechas")
    class Rango {

        @Test
        @DisplayName("rechaza una fecha inicial posterior a la final")
        void rangoInvertido() {
            assertThatThrownBy(() -> servicio.ocupacion(HASTA, DESDE))
                    .isInstanceOf(ParametroInvalidoException.class)
                    .hasMessageContaining("no puede ser posterior");
        }

        @Test
        @DisplayName("rechaza un periodo de mas de un ano")
        void periodoDemasiadoLargo() {
            assertThatThrownBy(() -> servicio.ocupacion(DESDE, DESDE.plusYears(2)))
                    .isInstanceOf(ParametroInvalidoException.class)
                    .hasMessageContaining("366 dias");
        }

        @Test
        @DisplayName("un solo dia es un rango valido")
        void unSoloDia() {
            when(origen.listarCanchas()).thenReturn(List.of(cancha(1L, "Padel 1", "PADEL", true)));
            when(origen.resumenDeReservas(any(), any())).thenReturn(new ResumenReservasDto(
                    DESDE, DESDE, 0, 0, 0, List.of(), List.of()));

            OcupacionResponse ocupacion = servicio.ocupacion(DESDE, DESDE);

            assertThat(ocupacion.diasDelPeriodo()).isEqualTo(1);
            assertThat(ocupacion.horasDisponiblesTotales()).isEqualTo(15.0);
        }

        @Test
        @DisplayName("la validacion se aplica en los cuatro reportes, no solo en ocupacion")
        void validaEnTodosLosReportes() {
            assertThatThrownBy(() -> servicio.reservasPorPeriodo(HASTA, DESDE))
                    .isInstanceOf(ParametroInvalidoException.class);
            assertThatThrownBy(() -> servicio.cancelaciones(HASTA, DESDE))
                    .isInstanceOf(ParametroInvalidoException.class);
            assertThatThrownBy(() -> servicio.demanda(HASTA, DESDE))
                    .isInstanceOf(ParametroInvalidoException.class);
            assertThatThrownBy(() -> servicio.tablero(HASTA, DESDE))
                    .isInstanceOf(ParametroInvalidoException.class);
        }
    }
}
