package ec.edu.maestria.canchas.reservas.service;

import ec.edu.maestria.canchas.reservas.domain.EstadoReserva;
import ec.edu.maestria.canchas.reservas.domain.Reserva;
import ec.edu.maestria.canchas.reservas.dto.ResumenCancha;
import ec.edu.maestria.canchas.reservas.dto.ResumenDia;
import ec.edu.maestria.canchas.reservas.dto.ResumenReservasResponse;
import ec.edu.maestria.canchas.reservas.repository.ReservaRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Agregados de reservas que consume ms-reportes.
 *
 * <p>La agregacion se resuelve en el microservicio dueno de los datos y se
 * publica ya calculada: ms-reportes nunca lee reservas_db directamente.</p>
 */
@Service
public class ResumenService {

    private final ReservaRepository reservaRepository;

    public ResumenService(ReservaRepository reservaRepository) {
        this.reservaRepository = reservaRepository;
    }

    @Transactional(readOnly = true)
    public ResumenReservasResponse resumen(LocalDate desde, LocalDate hasta) {
        List<Reserva> reservas = reservaRepository
                .findByFechaBetweenOrderByFechaDescHoraInicioDesc(desde, hasta);

        Map<Long, Acumulador> porCancha = new LinkedHashMap<>();
        Map<LocalDate, long[]> porDia = new LinkedHashMap<>();

        for (Reserva reserva : reservas) {
            Acumulador acumulador = porCancha.computeIfAbsent(reserva.getCanchaId(),
                    id -> new Acumulador(id, reserva.getCanchaNombre(), reserva.getDeporteCodigo()));
            long[] dia = porDia.computeIfAbsent(reserva.getFecha(), f -> new long[2]);

            long estadoId = reserva.getEstado().getId();
            if (estadoId == EstadoReserva.ID_CANCELADA) {
                acumulador.canceladas++;
                dia[1]++;
            } else {
                if (estadoId == EstadoReserva.ID_CONFIRMADA) {
                    acumulador.vigentes++;
                } else {
                    acumulador.finalizadas++;
                }
                acumulador.minutos += Duration.between(reserva.getHoraInicio(), reserva.getHoraFin()).toMinutes();
                dia[0]++;
            }
        }

        List<ResumenCancha> resumenCanchas = porCancha.values().stream()
                .map(Acumulador::aDto)
                .sorted(Comparator.comparingLong(ResumenCancha::reservasEfectivas).reversed())
                .toList();

        List<ResumenDia> resumenDias = new ArrayList<>();
        porDia.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> resumenDias.add(new ResumenDia(e.getKey(), e.getValue()[0], e.getValue()[1])));

        long totalReservas = resumenCanchas.stream().mapToLong(ResumenCancha::reservasEfectivas).sum();
        long totalCanceladas = resumenCanchas.stream().mapToLong(ResumenCancha::reservasCanceladas).sum();
        long totalMinutos = resumenCanchas.stream().mapToLong(ResumenCancha::minutosReservados).sum();

        return new ResumenReservasResponse(desde, hasta, totalReservas, totalCanceladas, totalMinutos,
                resumenCanchas, resumenDias);
    }

    /** Acumulador mutable interno; se convierte a un record inmutable al final. */
    private static final class Acumulador {
        private final Long canchaId;
        private final String canchaNombre;
        private final String deporteCodigo;
        private long vigentes;
        private long finalizadas;
        private long canceladas;
        private long minutos;

        private Acumulador(Long canchaId, String canchaNombre, String deporteCodigo) {
            this.canchaId = canchaId;
            this.canchaNombre = canchaNombre;
            this.deporteCodigo = deporteCodigo;
        }

        private ResumenCancha aDto() {
            return new ResumenCancha(canchaId, canchaNombre, deporteCodigo,
                    vigentes, finalizadas, canceladas, minutos);
        }
    }
}
