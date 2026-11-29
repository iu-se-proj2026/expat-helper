package com.example.expatdocuments;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(
    info =
        @Info(
            title = "Expat Bureaucracy Helper API",
            version = "1.0.0",
            description =
                "API for uploading, organizing, updating, and downloading personal documents."))
public class ExpatDocumentsApplication {
  public static void main(String[] args) {
    SpringApplication.run(ExpatDocumentsApplication.class, args);
  }
}
