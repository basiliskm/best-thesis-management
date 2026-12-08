package gr.aueb.cf.galaxis.core;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
        name = "Bearer Authentication",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer"
)
public class OpenApiConfig {
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("GalAxis API")
                .version("0.2.0")
                .description("""
                        REST API for GalAxis, a job board with a hiring pipeline.
                        Companies publish job postings; candidates apply with a CV, and every
                        application moves through screening, interviews and an offer.
                        """)
                .contact(new Contact()
                        .name("Vasilis Karamichailidis")
                        .url("https://github.com/basiliskm")));
    }
}
