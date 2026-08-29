package ec.edu.maestria.canchas.reportes.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Clientes HTTP hacia los microservicios de los que ms-reportes lee informacion. */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient canchasRestClient(@Value("${app.canchas.url}") String url,
                                        @Value("${app.http.timeout-segundos}") long timeout) {
        return construir(url, timeout);
    }

    @Bean
    public RestClient reservasRestClient(@Value("${app.reservas.url}") String url,
                                         @Value("${app.http.timeout-segundos}") long timeout) {
        return construir(url, timeout);
    }

    private RestClient construir(String urlBase, long timeoutSegundos) {
        var settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(Duration.ofSeconds(timeoutSegundos))
                .withReadTimeout(Duration.ofSeconds(timeoutSegundos));
        return RestClient.builder()
                .baseUrl(urlBase)
                .requestFactory(ClientHttpRequestFactories.get(settings))
                .build();
    }
}
