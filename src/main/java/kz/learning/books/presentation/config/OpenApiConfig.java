package kz.learning.books.presentation.config;

import io.swagger.v3.oas.models.OpenAPI;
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
}
