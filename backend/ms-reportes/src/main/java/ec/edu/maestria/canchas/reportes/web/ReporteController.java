package ec.edu.maestria.canchas.reportes.web;

import ec.edu.maestria.canchas.reportes.dto.CancelacionesResponse;
import ec.edu.maestria.canchas.reportes.dto.DemandaResponse;
import ec.edu.maestria.canchas.reportes.dto.OcupacionResponse;
import ec.edu.maestria.canchas.reportes.dto.ReservasPorPeriodoResponse;
import ec.edu.maestria.canchas.reportes.dto.TableroResponse;
import ec.edu.maestria.canchas.reportes.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reportes basicos de ocupacion y uso. Modulo de solo lectura reservado al
 * rol ADMINISTRADOR (la restriccion se aplica en {@code SecurityConfig}).
 *
 * <p>Si no se indica el rango, se reportan los ultimos 30 dias.</p>
 */
@RestController
@RequestMapping("/api/reportes")
@Tag(name = "Reportes", description = "Ocupacion, reservas por periodo, cancelaciones y demanda")
public class ReporteController {

    private static final int DIAS_POR_DEFECTO = 30;

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/ocupacion")
    @Operation(summary = "Porcentaje de ocupacion por cancha",
            description = "Horas reservadas sobre horas ofertadas en el horario de atencion.")
    public OcupacionResponse ocupacion(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.ocupacion(desde(desde), hasta(hasta));
    }

    @GetMapping("/reservas-por-periodo")
    @Operation(summary = "Numero de reservas por dia, por deporte y por cancha")
    public ReservasPorPeriodoResponse reservasPorPeriodo(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.reservasPorPeriodo(desde(desde), hasta(hasta));
    }

    @GetMapping("/cancelaciones")
    @Operation(summary = "Cancelaciones del periodo y tasa de cancelacion")
    public CancelacionesResponse cancelaciones(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.cancelaciones(desde(desde), hasta(hasta));
    }

    @GetMapping("/demanda")
    @Operation(summary = "Canchas con mayor y menor demanda")
    public DemandaResponse demanda(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.demanda(desde(desde), hasta(hasta));
    }

    @GetMapping("/tablero")
    @Operation(summary = "Tablero completo en una sola llamada",
            description = "Devuelve los cuatro reportes juntos; es el endpoint que consume mf-reportes.")
    public TableroResponse tablero(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.tablero(desde(desde), hasta(hasta));
    }

    private LocalDate desde(LocalDate valor) {
        return valor != null ? valor : LocalDate.now().minusDays(DIAS_POR_DEFECTO);
    }

    private LocalDate hasta(LocalDate valor) {
        return valor != null ? valor : LocalDate.now();
    }
}
