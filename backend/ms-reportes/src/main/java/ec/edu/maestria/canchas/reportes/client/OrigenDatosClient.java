package ec.edu.maestria.canchas.reportes.client;

import ec.edu.maestria.canchas.reportes.exception.ServicioNoDisponibleException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Unico punto de acceso a los datos de otros microservicios.
 *
 * <p>ms-reportes no consulta reservas_db ni canchas_db: pide la informacion ya
 * agregada a sus duenos, reenviando el token del administrador que solicito el
 * reporte.</p>
 */
@Component
public class OrigenDatosClient {

    private static final Logger log = LoggerFactory.getLogger(OrigenDatosClient.class);

    private final RestClient canchas;
    private final RestClient reservas;

    public OrigenDatosClient(@Qualifier("canchasRestClient") RestClient canchas,
                             @Qualifier("reservasRestClient") RestClient reservas) {
        this.canchas = canchas;
        this.reservas = reservas;
    }

    /** Catalogo completo, incluidas las canchas inactivas que tengan historico. */
    public List<CanchaDto> listarCanchas() {
        try {
            CanchaDto[] respuesta = canchas.get()
                    .uri("/api/canchas")
                    .header(HttpHeaders.AUTHORIZATION, tokenActual())
                    .retrieve()
                    .body(CanchaDto[].class);
            return respuesta == null ? List.of() : Arrays.asList(respuesta);
        } catch (RestClientException e) {
            throw fallo("ms-canchas", e);
        }
    }

    public ResumenReservasDto resumenDeReservas(LocalDate desde, LocalDate hasta) {
        try {
            ResumenReservasDto respuesta = reservas.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/reservas/resumen")
                            .queryParam("desde", desde.toString())
                            .queryParam("hasta", hasta.toString())
                            .build())
                    .header(HttpHeaders.AUTHORIZATION, tokenActual())
                    .retrieve()
                    .body(ResumenReservasDto.class);
            if (respuesta == null) {
                throw new ServicioNoDisponibleException("ms-reservas devolvio una respuesta vacia");
            }
            return respuesta;
        } catch (RestClientException e) {
            throw fallo("ms-reservas", e);
        }
    }

    private ServicioNoDisponibleException fallo(String servicio, Exception e) {
        log.error("Fallo la comunicacion con {}: {}", servicio, e.getMessage());
        return new ServicioNoDisponibleException("No se pudo obtener informacion de " + servicio
                + ". Verifique que el microservicio este en ejecucion.");
    }

    private String tokenActual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            String cabecera = atributos.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
            return cabecera == null ? "" : cabecera;
        }
        return "";
    }
}
