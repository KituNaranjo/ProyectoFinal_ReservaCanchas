package ec.edu.maestria.canchas.reportes.service;

import ec.edu.maestria.canchas.reportes.client.CanchaDto;
import ec.edu.maestria.canchas.reportes.client.OrigenDatosClient;
import ec.edu.maestria.canchas.reportes.client.ResumenReservasDto;
import ec.edu.maestria.canchas.reportes.dto.CancelacionesResponse;
import ec.edu.maestria.canchas.reportes.dto.DemandaResponse;
import ec.edu.maestria.canchas.reportes.dto.OcupacionCancha;
import ec.edu.maestria.canchas.reportes.dto.OcupacionResponse;
import ec.edu.maestria.canchas.reportes.dto.ReservasPorPeriodoResponse;
import ec.edu.maestria.canchas.reportes.dto.TableroResponse;
import ec.edu.maestria.canchas.reportes.exception.ParametroInvalidoException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Construccion de los reportes basicos del alcance funcional (seccion 3.3.5).
 *
 * <p>El servicio no consulta ninguna base de datos: cruza los agregados de
 * ms-reservas con el horario de atencion de ms-canchas. El porcentaje de
 * ocupacion es, por definicion del alcance, horas reservadas sobre horas
 * disponibles en el periodo.</p>
 */
@Service
public class ReporteService {

    /** Numero de canchas que se muestran en los rankings de demanda. */
    private static final int TAMANO_RANKING = 3;
    private static final int DIAS_MAXIMOS_PERIODO = 366;

    private final OrigenDatosClient origen;

    public ReporteService(OrigenDatosClient origen) {
        this.origen = origen;
    }

    // ------------------------------------------------------------- ocupacion

    public OcupacionResponse ocupacion(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return ocupacion(desde, hasta, origen.listarCanchas(), origen.resumenDeReservas(desde, hasta));
    }

    private OcupacionResponse ocupacion(LocalDate desde, LocalDate hasta,
                                        List<CanchaDto> canchas, ResumenReservasDto resumen) {
        long dias = ChronoUnit.DAYS.between(desde, hasta) + 1;
        Map<Long, ResumenReservasDto.ResumenCanchaDto> agregados = resumen.porCancha().stream()
                .collect(Collectors.toMap(ResumenReservasDto.ResumenCanchaDto::canchaId,
                        Function.identity(), (a, b) -> a));

        List<OcupacionCancha> detalle = canchas.stream()
                .map(cancha -> {
                    var agregado = agregados.get(cancha.id());
                    long minutosReservados = agregado == null ? 0 : agregado.minutosReservados();
                    long reservas = agregado == null ? 0 : agregado.reservasEfectivas();
                    // Una cancha inactiva ya no oferta horario, pero puede tener
                    // historico: se muestra con 0 horas disponibles.
                    double horasDisponibles = cancha.activa()
                            ? redondear(cancha.minutosReservablesPorDia() * dias / 60.0)
                            : 0.0;
                    double horasReservadas = redondear(minutosReservados / 60.0);
                    return new OcupacionCancha(cancha.id(), cancha.nombre(), cancha.deporteCodigo(),
                            cancha.activa(), reservas, horasReservadas, horasDisponibles,
                            porcentaje(horasReservadas, horasDisponibles));
                })
                .sorted(Comparator.comparingDouble(OcupacionCancha::porcentajeOcupacion).reversed())
                .toList();

        double reservadasTotales = redondear(detalle.stream()
                .mapToDouble(OcupacionCancha::horasReservadas).sum());
        double disponiblesTotales = redondear(detalle.stream()
                .mapToDouble(OcupacionCancha::horasDisponibles).sum());

        return new OcupacionResponse(desde, hasta, dias, reservadasTotales, disponiblesTotales,
                porcentaje(reservadasTotales, disponiblesTotales), detalle);
    }

    // --------------------------------------------------- reservas por periodo

    public ReservasPorPeriodoResponse reservasPorPeriodo(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return reservasPorPeriodo(desde, hasta, origen.resumenDeReservas(desde, hasta));
    }

    private ReservasPorPeriodoResponse reservasPorPeriodo(LocalDate desde, LocalDate hasta,
                                                          ResumenReservasDto resumen) {
        List<ReservasPorPeriodoResponse.PuntoSerie> porDia = resumen.porDia().stream()
                .map(d -> new ReservasPorPeriodoResponse.PuntoSerie(d.fecha(), d.reservas(), d.cancelaciones()))
                .toList();

        Map<String, Long> acumuladoPorDeporte = new LinkedHashMap<>();
        for (var cancha : resumen.porCancha()) {
            acumuladoPorDeporte.merge(cancha.deporteCodigo(), cancha.reservasEfectivas(), Long::sum);
        }
        List<ReservasPorPeriodoResponse.PuntoCategoria> porDeporte = acumuladoPorDeporte.entrySet().stream()
                .map(e -> new ReservasPorPeriodoResponse.PuntoCategoria(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(ReservasPorPeriodoResponse.PuntoCategoria::reservas).reversed())
                .toList();

        List<ReservasPorPeriodoResponse.PuntoCategoria> porCancha = resumen.porCancha().stream()
                .map(c -> new ReservasPorPeriodoResponse.PuntoCategoria(c.canchaNombre(), c.reservasEfectivas()))
                .sorted(Comparator.comparingLong(ReservasPorPeriodoResponse.PuntoCategoria::reservas).reversed())
                .toList();

        return new ReservasPorPeriodoResponse(desde, hasta, resumen.totalReservas(),
                porDia, porDeporte, porCancha);
    }

    // ---------------------------------------------------------- cancelaciones

    public CancelacionesResponse cancelaciones(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return cancelaciones(desde, hasta, origen.resumenDeReservas(desde, hasta));
    }

    private CancelacionesResponse cancelaciones(LocalDate desde, LocalDate hasta,
                                                ResumenReservasDto resumen) {
        List<CancelacionesResponse.DetalleCancelacion> porCancha = resumen.porCancha().stream()
                .filter(c -> c.reservasCanceladas() > 0)
                .map(c -> new CancelacionesResponse.DetalleCancelacion(
                        c.canchaId(), c.canchaNombre(), c.deporteCodigo(), c.reservasCanceladas()))
                .sorted(Comparator.comparingLong(
                        CancelacionesResponse.DetalleCancelacion::cancelaciones).reversed())
                .toList();

        List<CancelacionesResponse.PuntoDia> porDia = resumen.porDia().stream()
                .filter(d -> d.cancelaciones() > 0)
                .map(d -> new CancelacionesResponse.PuntoDia(d.fecha(), d.cancelaciones()))
                .toList();

        long registradas = resumen.totalReservas() + resumen.totalCanceladas();
        return new CancelacionesResponse(desde, hasta, resumen.totalCanceladas(), registradas,
                porcentaje(resumen.totalCanceladas(), registradas), porCancha, porDia);
    }

    // ----------------------------------------------------------------- demanda

    public DemandaResponse demanda(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return demanda(desde, hasta, ocupacion(desde, hasta,
                origen.listarCanchas(), origen.resumenDeReservas(desde, hasta)));
    }

    /**
     * Rankings de demanda. Solo se consideran las canchas activas: una cancha
     * inactiva siempre tendria cero reservas y ocuparia el ranking inferior sin
     * aportar informacion util al administrador.
     */
    private DemandaResponse demanda(LocalDate desde, LocalDate hasta, OcupacionResponse ocupacion) {
        List<OcupacionCancha> activas = ocupacion.canchas().stream()
                .filter(OcupacionCancha::activa)
                .sorted(Comparator.comparingLong(OcupacionCancha::reservas).reversed())
                .toList();

        // La cabecera nunca pasa de la mitad del catalogo, para que siempre
        // quede algo que mostrar en la cola.
        int cabecera = Math.min(TAMANO_RANKING, (activas.size() + 1) / 2);
        List<OcupacionCancha> mayor = activas.stream().limit(cabecera).toList();

        // Con pocas canchas activas, un top-3 y un bottom-3 fijos mostrarian la
        // misma cancha en ambas listas y el reporte perderia sentido. La cola
        // se recorta a lo que quede fuera de la cabecera.
        int cola = Math.min(TAMANO_RANKING, activas.size() - cabecera);
        List<OcupacionCancha> menor = cola <= 0
                ? List.of()
                : activas.stream()
                        .sorted(Comparator.comparingLong(OcupacionCancha::reservas))
                        .limit(cola)
                        .toList();

        return new DemandaResponse(desde, hasta, mayor, menor);
    }

    // ----------------------------------------------------------------- tablero

    /**
     * Compone los cuatro reportes con una sola lectura de cada origen, en lugar
     * de repetir las llamadas remotas una vez por indicador.
     */
    public TableroResponse tablero(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        List<CanchaDto> canchas = origen.listarCanchas();
        ResumenReservasDto resumen = origen.resumenDeReservas(desde, hasta);

        OcupacionResponse ocupacion = ocupacion(desde, hasta, canchas, resumen);
        return new TableroResponse(desde, hasta,
                ocupacion,
                reservasPorPeriodo(desde, hasta, resumen),
                cancelaciones(desde, hasta, resumen),
                demanda(desde, hasta, ocupacion));
    }

    // ------------------------------------------------------------------ apoyo

    private void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new ParametroInvalidoException(
                    "La fecha inicial no puede ser posterior a la fecha final");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > DIAS_MAXIMOS_PERIODO) {
            throw new ParametroInvalidoException(
                    "El periodo consultado no puede superar " + DIAS_MAXIMOS_PERIODO + " dias");
        }
    }

    private static double porcentaje(double parte, double total) {
        return total <= 0 ? 0.0 : redondear(parte * 100.0 / total);
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
