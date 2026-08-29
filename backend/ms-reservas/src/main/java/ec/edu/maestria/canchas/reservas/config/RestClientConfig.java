package ec.edu.maestria.canchas.reservas.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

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
