package ec.edu.maestria.canchas.canchas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.maestria.canchas.canchas.domain.Cancha;
import ec.edu.maestria.canchas.canchas.domain.Deporte;
import ec.edu.maestria.canchas.canchas.dto.CanchaRequest;
import ec.edu.maestria.canchas.canchas.dto.CanchaResponse;
import ec.edu.maestria.canchas.canchas.exception.RecursoNoEncontradoException;
import ec.edu.maestria.canchas.canchas.exception.ReglaNegocioException;
import ec.edu.maestria.canchas.canchas.repository.CanchaRepository;
import ec.edu.maestria.canchas.canchas.repository.DeporteRepository;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Coherencia del catalogo de canchas (RN-07).
 *
 * <p>El foco esta en las validaciones que impiden dejar una cancha en un
 * estado del que no se pueda reservar nunca.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CanchaService (RN-07)")
class CanchaServiceTest {

    @Mock private CanchaRepository canchaRepository;
    @Mock private DeporteRepository deporteRepository;

    private CanchaService servicio;

    private static Deporte deporte(long id, String codigo, String nombre) {
        Deporte deporte = new Deporte();
        deporte.setId(id);
        deporte.setCodigo(codigo);
        deporte.setNombre(nombre);
        return deporte;
    }

    private static final Deporte PADEL = deporte(1L, "PADEL", "Padel");
    private static final Deporte TENIS = deporte(2L, "TENIS", "Tenis");

    private static Cancha cancha(long id, String nombre, Deporte deporte,
                                 String apertura, String cierre, boolean activa) {
        Cancha cancha = new Cancha();
        cancha.setId(id);
        cancha.setNombre(nombre);
        cancha.setDeporte(deporte);
        cancha.setHoraApertura(LocalTime.parse(apertura));
        cancha.setHoraCierre(LocalTime.parse(cierre));
        cancha.setDuracionBloqueMinutos(60);
        cancha.setActiva(activa);
        return cancha;
    }

    private static CanchaRequest solicitud(String nombre, String deporte, String apertura,
                                           String cierre, int duracion) {
        return new CanchaRequest(nombre, deporte, LocalTime.parse(apertura),
                LocalTime.parse(cierre), duracion, "Bloque A");
    }

    @BeforeEach
    void prepararServicio() {
        servicio = new CanchaService(canchaRepository, deporteRepository);
        lenient().when(deporteRepository.findByCodigoIgnoreCase("PADEL")).thenReturn(Optional.of(PADEL));
        lenient().when(deporteRepository.findByCodigoIgnoreCase("TENIS")).thenReturn(Optional.of(TENIS));
    }

    // =====================================================================
    @Nested
    @DisplayName("crear")
    class Crear {

        @Test
        @DisplayName("crea la cancha activa y con los datos normalizados")
        void creaLaCancha() {
            when(canchaRepository.existsByNombreIgnoreCase(anyString())).thenReturn(false);

            CanchaResponse respuesta = servicio.crear(
                    solicitud("  Padel 4 - Central  ", "PADEL", "07:00", "22:00", 60));

            assertThat(respuesta.nombre()).isEqualTo("Padel 4 - Central");
            assertThat(respuesta.deporteCodigo()).isEqualTo("PADEL");
            assertThat(respuesta.activa()).isTrue();
            verify(canchaRepository).save(any(Cancha.class));
        }

        @Test
        @DisplayName("rechaza un nombre ya existente")
        void nombreDuplicado() {
            when(canchaRepository.existsByNombreIgnoreCase("Padel 1")).thenReturn(true);

            assertThatThrownBy(() -> servicio.crear(solicitud("Padel 1", "PADEL", "07:00", "22:00", 60)))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("Ya existe una cancha");
            verify(canchaRepository, never()).save(any());
        }

        @Test
        @DisplayName("rechaza una hora de cierre anterior o igual a la de apertura")
        void horarioInvertido() {
            assertThatThrownBy(() -> servicio.crear(solicitud("X", "PADEL", "22:00", "08:00", 60)))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("posterior a la hora de apertura");

            assertThatThrownBy(() -> servicio.crear(solicitud("X", "PADEL", "10:00", "10:00", 60)))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("posterior a la hora de apertura");
        }

        @ParameterizedTest(name = "una duracion de {0} minutos no es valida")
        @ValueSource(ints = {0, 15, 45, 61, 100, 180})
        void duracionNoPermitida(int duracion) {
            assertThatThrownBy(() ->
                    servicio.crear(solicitud("X", "PADEL", "07:00", "22:00", duracion)))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("30, 60, 90 o 120");
        }

        @ParameterizedTest(name = "una duracion de {0} minutos si es valida")
        @ValueSource(ints = {30, 60, 90, 120})
        void duracionPermitida(int duracion) {
            when(canchaRepository.existsByNombreIgnoreCase(anyString())).thenReturn(false);

            assertThat(servicio.crear(solicitud("X", "PADEL", "07:00", "22:00", duracion))).isNotNull();
        }

        @Test
        @DisplayName("rechaza un horario que no da ni para un bloque completo")
        void horarioMasCortoQueUnBloque() {
            // De 07:00 a 08:00 hay 60 minutos: no cabe un bloque de 120 y la
            // cancha quedaria publicada pero sin ningun horario reservable.
            assertThatThrownBy(() -> servicio.crear(solicitud("X", "PADEL", "07:00", "08:00", 120)))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("no alcanza para un bloque");
        }

        @Test
        @DisplayName("un horario que da para exactamente un bloque si es valido")
        void horarioDeUnSoloBloque() {
            when(canchaRepository.existsByNombreIgnoreCase(anyString())).thenReturn(false);

            assertThat(servicio.crear(solicitud("X", "PADEL", "07:00", "08:00", 60))).isNotNull();
        }

        @Test
        @DisplayName("rechaza un deporte que no existe en el catalogo")
        void deporteInexistente() {
            when(canchaRepository.existsByNombreIgnoreCase(anyString())).thenReturn(false);
            when(deporteRepository.findByCodigoIgnoreCase("CURLING")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.crear(solicitud("X", "CURLING", "07:00", "22:00", 60)))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("no existe en el catalogo");
        }

        @Test
        @DisplayName("una ubicacion vacia se guarda como nula, no como cadena en blanco")
        void ubicacionVacia() {
            when(canchaRepository.existsByNombreIgnoreCase(anyString())).thenReturn(false);
            CanchaRequest sinUbicacion = new CanchaRequest("X", "PADEL",
                    LocalTime.of(7, 0), LocalTime.of(22, 0), 60, "   ");

            assertThat(servicio.crear(sinUbicacion).ubicacion()).isNull();
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("actualizar e inactivar")
    class Modificar {

        @Test
        @DisplayName("permite conservar el mismo nombre al editar la propia cancha")
        void mismoNombreAlEditar() {
            when(canchaRepository.findById(1L)).thenReturn(
                    Optional.of(cancha(1L, "Padel 1", PADEL, "07:00", "22:00", true)));
            when(canchaRepository.existsByNombreIgnoreCaseAndIdNot("Padel 1", 1L)).thenReturn(false);

            CanchaResponse respuesta = servicio.actualizar(
                    1L, solicitud("Padel 1", "PADEL", "08:00", "23:00", 60));

            assertThat(respuesta.horaApertura()).isEqualTo(LocalTime.of(8, 0));
            assertThat(respuesta.horaCierre()).isEqualTo(LocalTime.of(23, 0));
        }

        @Test
        @DisplayName("rechaza tomar el nombre de otra cancha existente")
        void nombreDeOtraCancha() {
            when(canchaRepository.findById(1L)).thenReturn(
                    Optional.of(cancha(1L, "Padel 1", PADEL, "07:00", "22:00", true)));
            when(canchaRepository.existsByNombreIgnoreCaseAndIdNot("Padel 2", 1L)).thenReturn(true);

            assertThatThrownBy(() ->
                    servicio.actualizar(1L, solicitud("Padel 2", "PADEL", "07:00", "22:00", 60)))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("Ya existe otra cancha");
        }

        @Test
        @DisplayName("inactivar no elimina: la cancha sigue existiendo con activa=false")
        void inactivarConservaLaFila() {
            Cancha padel = cancha(1L, "Padel 1", PADEL, "07:00", "22:00", true);
            when(canchaRepository.findById(1L)).thenReturn(Optional.of(padel));

            assertThat(servicio.cambiarEstado(1L, false).activa()).isFalse();
            assertThat(padel.isActiva()).isFalse();
            verify(canchaRepository, never()).delete(any());
            verify(canchaRepository, never()).deleteById(any());
        }

        @Test
        @DisplayName("una cancha inexistente devuelve recurso no encontrado")
        void canchaInexistente() {
            when(canchaRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.obtener(99L))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("99");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("listado y filtros")
    class Listado {

        private void catalogo() {
            when(canchaRepository.findAllByOrderByDeporte_NombreAscNombreAsc()).thenReturn(List.of(
                    cancha(1L, "Padel 1", PADEL, "07:00", "22:00", true),
                    cancha(2L, "Padel 2", PADEL, "08:00", "21:00", true),
                    cancha(3L, "Padel 3", PADEL, "07:00", "22:00", false),
                    cancha(4L, "Tenis 1", TENIS, "07:00", "21:00", true)));
        }

        @Test
        @DisplayName("sin filtros devuelve el catalogo completo, activas e inactivas")
        void sinFiltros() {
            catalogo();

            assertThat(servicio.listar(null, null)).hasSize(4);
        }

        @Test
        @DisplayName("filtra por estado")
        void filtraPorEstado() {
            catalogo();

            assertThat(servicio.listar(null, true)).hasSize(3);
            assertThat(servicio.listar(null, false)).hasSize(1);
        }

        @Test
        @DisplayName("filtra por deporte sin distinguir mayusculas")
        void filtraPorDeporte() {
            catalogo();

            assertThat(servicio.listar("PADEL", null)).hasSize(3);
            assertThat(servicio.listar("padel", null)).hasSize(3);
            assertThat(servicio.listar("  Padel  ", null)).hasSize(3);
            assertThat(servicio.listar("TENIS", null)).hasSize(1);
        }

        @Test
        @DisplayName("combina ambos filtros")
        void combinaFiltros() {
            catalogo();

            assertThat(servicio.listar("PADEL", true)).hasSize(2);
        }

        @Test
        @DisplayName("una cadena vacia se trata como ausencia de filtro")
        void filtroVacio() {
            catalogo();

            assertThat(servicio.listar("", null)).hasSize(4);
            assertThat(servicio.listar("   ", null)).hasSize(4);
        }
    }
}
