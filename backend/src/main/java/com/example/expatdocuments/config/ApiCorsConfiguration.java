package com.example.expatdocuments.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Configures allowed cross-origin requests for the API and OpenAPI documentation. */
@Configuration
public class ApiCorsConfiguration implements WebMvcConfigurer {
    /** Origins allowed to access the API. */
    private final String[] allowedOrigins;

    /**
      * Creates the CORS configuration.
      *
      * @param configuredAllowedOrigins configured browser origins allowed by CORS
      */
    public ApiCorsConfiguration(
            @Value("${app.cors.allowed-origins}") final String[] configuredAllowedOrigins) {
        this.allowedOrigins = configuredAllowedOrigins;
    }

    /**
      * Registers CORS policies for API and OpenAPI endpoints.
      *
      * @implSpec Implementations must preserve the configured origin restrictions.
      * @param registry registry used to add CORS mappings
      */
    @Override
    public void addCorsMappings(final CorsRegistry registry) {
        registry
                .addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE")
                .allowedHeaders("*");
        registry
                .addMapping("/v3/api-docs")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET")
                .allowedHeaders("*");
    }
}
