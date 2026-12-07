package gr.aueb.cf.best.core;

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
                .title("BeST API")
                .version("0.1.0")
                .description("""
                        REST API for BeST, a thesis management system for Greek universities.
                        Students browse thesis topics and apply; professors approve, supervise,
                        review submissions and grade.
                        """)
                .contact(new Contact()
                        .name("Vasilis Karamichailidis")
                        .url("https://github.com/basiliskm")));
    }
}
