package com.travelbuddy.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Describes the REST API for the generated Swagger UI at /swagger-ui.html.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI travelBuddyOpenApi() {
        return new OpenAPI().info(new Info()
            .title("TravelBuddy AI API")
            .version("1.0.0")
            .description("REST API for the TravelBuddy AI travel companion: chat, RAG search, bookings, "
                + "reviews, authentication, payments and the admin dashboard.")
            .contact(new Contact().name("TravelBuddy AI")));
    }
}
