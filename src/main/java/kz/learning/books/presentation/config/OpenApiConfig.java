package kz.learning.books.presentation.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Profile;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** API documentation configuration. */
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI booksOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Учебный каталог книг")
                .description("REST API: Spring Boot, PostgreSQL и архитектура с портом хранилища")
                .version("1.0"));
    }

    @Bean
    @Profile("eds")
    OpenApiCustomizer edsSwagger() {
        return api -> {
            if (api.getComponents() == null) api.setComponents(new Components());
            api.getComponents().addSecuritySchemes("bookBearer",
                    new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"));
            if (api.getPaths() == null) return;
            api.getPaths().forEach((path, item) -> {
                if (path.equals("/api/books") || path.startsWith("/api/books/")) {
                    for (var operation : item.readOperations()) {
                        operation.addSecurityItem(new SecurityRequirement().addList("bookBearer"));
                    }
                }
            });
        };
    }
}
