package com.example.expatdocuments.document;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
  * Validated metadata supplied when updating a document.
  *
  * @param name display name for the document
  * @param tags tags to associate with the document
  */
public record DocumentMetadataRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 20) List<@Size(max = 50) String> tags) {
}
