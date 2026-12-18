package ma.enset.sd.examen.analytics.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI analyticsServiceOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Analytics-Service API")
                .description("Real Time Data Analytics avec Kafka Streams - nombre et total des commandes sur une fenetre temporelle de 5 secondes (Examen Blanc Systemes Distribues)")
                .version("1.0.0"));
    }
}
