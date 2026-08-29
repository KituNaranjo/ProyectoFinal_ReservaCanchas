package ec.edu.maestria.canchas.reservas.service;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FinalizacionScheduler {

    private static final long CADA_CINCO_MINUTOS = 5 * 60 * 1000L;

    private final ReservaService reservaService;

    public FinalizacionScheduler(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alArrancar() {
        reservaService.finalizarVencidas();
    }

    @Scheduled(fixedDelay = CADA_CINCO_MINUTOS)
    public void periodicamente() {
        reservaService.finalizarVencidas();
    }
}
