package ec.edu.maestria.canchas.reservas.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentacion OpenAPI 3 (entregable E3). */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ms-reservas API")
                        .version("1.0.0")
                        .description("""
                                Disponibilidad, creacion y cancelacion de reservas.

                                Reglas de negocio implementadas: RN-01 (bloques horarios), \
                                RN-02 (sin solapamiento), RN-03 (cancelacion por dueno o \
                                administrador), RN-04 (no se cancela el pasado), RN-05 (la \
                                cancelacion libera el bloque), RN-06 (tope de reservas \
                                activas) y RN-08 (estados Confirmada / Cancelada / Finalizada)."""))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}
