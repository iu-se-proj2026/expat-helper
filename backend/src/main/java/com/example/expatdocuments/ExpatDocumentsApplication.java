package com.example.expatdocuments;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the Expat Documents application. */
@SpringBootApplication
@OpenAPIDefinition(
        info =
                @Info(
                        title = "Expat Bureaucracy Helper API",
                        version = "1.0.0",
                        description =
                                "API for uploading, organizing, updating, and downloading "
                                        + "personal documents."))
public class ExpatDocumentsApplication {
    /**
      * Starts the Spring application.
      *
      * @param args command-line arguments passed to Spring Boot
      */
    public static void main(final String[] args) {
        SpringApplication.run(ExpatDocumentsApplication.class, args);
    }
}
