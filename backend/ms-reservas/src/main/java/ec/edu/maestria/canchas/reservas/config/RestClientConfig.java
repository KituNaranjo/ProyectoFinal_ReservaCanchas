package ec.edu.maestria.canchas.reservas.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP hacia ms-canchas (comunicacion sincrona entre microservicios).
 *
 * <p>Propaga la cabecera {@code Authorization} de la peticion entrante para que
 * ms-canchas autorice la llamada con la identidad del usuario original, en
 * lugar de usar una credencial tecnica compartida.</p>
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient canchasRestClient(@Value("${app.canchas.url}") String urlBase,
                                        @Value("${app.canchas.timeout-segundos}") long timeoutSegundos) {
        var settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(Duration.ofSeconds(timeoutSegundos))
                .withReadTimeout(Duration.ofSeconds(timeoutSegundos));
        return RestClient.builder()
                .baseUrl(urlBase)
                .requestFactory(ClientHttpRequestFactories.get(settings))
                .build();
    }
}
