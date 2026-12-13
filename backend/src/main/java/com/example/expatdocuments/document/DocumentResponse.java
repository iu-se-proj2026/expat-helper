package com.example.expatdocuments.document;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
  * Document metadata returned by the API.
  *
  * @param id document identifier
  * @param name display name
  * @param tags associated tags
  * @param originalFilename original uploaded filename
  * @param contentType uploaded file media type
  * @param fileSize uploaded file size in bytes
  * @param uploadedAt upload time
  */
public record DocumentResponse(
        UUID id,
        String name,
        List<String> tags,
        String originalFilename,
        String contentType,
        long fileSize,
        Instant uploadedAt) {
    /**
      * Creates an API response from a persisted document.
      *
      * @param document source document
      * @return response with tags sorted case-insensitively
      */
    static DocumentResponse from(final Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getName(),
                document.getTags().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(),
                document.getOriginalFilename(),
                document.getContentType(),
                document.getFileSize(),
                document.getUploadedAt());
    }
}
