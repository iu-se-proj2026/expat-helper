package com.example.expatdocuments;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:expat_documents;DB_CLOSE_DELAY=-1",
      "spring.datasource.driver-class-name=org.h2.Driver",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "spring.sql.init.mode=never",
      "app.storage.endpoint=http://localhost:9000",
      "app.storage.region=us-east-1",
      "app.storage.access-key=test",
      "app.storage.secret-key=test",
      "app.storage.bucket=test"
    })
class ExpatDocumentsApplicationTest {
  @Autowired private WebApplicationContext applicationContext;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
  }

  @Test
  void applicationStartsAndServesDocumentAndOpenApiEndpoints() throws Exception {
    mockMvc
        .perform(get("/api/documents"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isEmpty());

    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/documents']").exists());
  }

  @Test
  void defaultCorsAllowsIpv6FrontendUploads() throws Exception {
    String origin = "http://[::1]:3000";

    mockMvc
        .perform(
            options("/api/documents")
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "POST"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", origin));

    mockMvc
        .perform(multipart("/api/documents").header("Origin", origin))
        .andExpect(status().isBadRequest())
        .andExpect(header().string("Access-Control-Allow-Origin", origin));
  }

  @Test
  void defaultCorsRejectsUnlistedOrigins() throws Exception {
    mockMvc
        .perform(
            options("/api/documents")
                .header("Origin", "http://example.com")
                .header("Access-Control-Request-Method", "POST"))
        .andExpect(status().isForbidden());
  }
}
