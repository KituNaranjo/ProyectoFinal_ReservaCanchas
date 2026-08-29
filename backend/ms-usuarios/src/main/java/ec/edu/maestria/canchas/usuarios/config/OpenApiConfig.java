package ec.edu.maestria.canchas.usuarios.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentacion OpenAPI 3 expuesta en {@code /swagger-ui.html} (entregable E3).
 */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ms-usuarios API")
                        .version("1.0.0")
                        .description("""
                                Microservicio de usuarios, roles y autenticacion del Sistema de \
                                Reserva de Canchas Deportivas.

                                Flujo de uso: POST /api/auth/registro o POST /api/auth/login \
                                devuelven un token JWT que debe enviarse en la cabecera \
                                Authorization: Bearer <token> al resto de microservicios.""")
                        .contact(new Contact().name("Maestria en Ingenieria de Software")))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}
