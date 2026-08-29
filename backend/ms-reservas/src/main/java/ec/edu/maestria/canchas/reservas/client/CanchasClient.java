package ec.edu.maestria.canchas.reservas.client;

import ec.edu.maestria.canchas.reservas.exception.RecursoNoEncontradoException;
import ec.edu.maestria.canchas.reservas.exception.ServicioNoDisponibleException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Integracion sincrona HTTP/REST con ms-canchas.
 *
 * <p>Cada llamada reenvia el token JWT del usuario que origino la peticion, de
 * modo que ms-canchas aplique sus propias reglas de autorizacion.</p>
 */
@Component
public class CanchasClient {

    private static final Logger log = LoggerFactory.getLogger(CanchasClient.class);

    private final RestClient restClient;

    public CanchasClient(RestClient canchasRestClient) {
        this.restClient = canchasRestClient;
    }

    /** @throws RecursoNoEncontradoException si la cancha no existe en el catalogo. */
    public CanchaDto obtenerCancha(Long canchaId) {
        try {
            CanchaDto cancha = restClient.get()
                    .uri("/api/canchas/{id}", canchaId)
                    .header(HttpHeaders.AUTHORIZATION, tokenDeLaPeticionActual())
                    .retrieve()
                    .body(CanchaDto.class);
            if (cancha == null) {
                throw new RecursoNoEncontradoException("No existe la cancha con id " + canchaId);
            }
            return cancha;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new RecursoNoEncontradoException("No existe la cancha con id " + canchaId);
            }
            throw fallo(e);
        } catch (ResourceAccessException e) {
            throw fallo(e);
        }
    }

    /** Bloqueos de mantenimiento de la cancha en una fecha concreta. */
    public List<BloqueoDto> obtenerBloqueos(Long canchaId, LocalDate fecha) {
        try {
            BloqueoDto[] bloqueos = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/canchas/{id}/bloqueos")
                            .queryParam("fecha", fecha.toString())
                            .build(canchaId))
                    .header(HttpHeaders.AUTHORIZATION, tokenDeLaPeticionActual())
                    .retrieve()
                    .body(BloqueoDto[].class);
            return bloqueos == null ? List.of() : Arrays.asList(bloqueos);
        } catch (HttpClientErrorException | ResourceAccessException e) {
            throw fallo(e);
        }
    }

    /** Catalogo completo, usado para construir la vista general de disponibilidad. */
    public List<CanchaDto> listarCanchasActivas() {
        try {
            CanchaDto[] canchas = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/canchas")
                            .queryParam("activa", true)
                            .build())
                    .header(HttpHeaders.AUTHORIZATION, tokenDeLaPeticionActual())
                    .retrieve()
                    .body(CanchaDto[].class);
            return canchas == null ? List.of() : Arrays.asList(canchas);
        } catch (HttpClientErrorException | ResourceAccessException e) {
            throw fallo(e);
        }
    }

    private ServicioNoDisponibleException fallo(Exception e) {
        log.error("Fallo la comunicacion con ms-canchas: {}", e.getMessage());
        return new ServicioNoDisponibleException(
                "El servicio de canchas no esta disponible en este momento. Intente nuevamente.");
    }

    /**
     * Recupera la cabecera Authorization de la peticion HTTP en curso para
     * reenviarla. Si no hay peticion en curso (por ejemplo desde una tarea
     * programada) devuelve cadena vacia.
     */
    private String tokenDeLaPeticionActual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            String cabecera = atributos.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
            return cabecera == null ? "" : cabecera;
        }
        return "";
    }
}
