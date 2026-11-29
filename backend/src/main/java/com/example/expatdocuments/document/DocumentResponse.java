package com.example.expatdocuments.document;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DocumentResponse(
    UUID id,
    String name,
    List<String> tags,
    String originalFilename,
    String contentType,
    long fileSize,
    Instant uploadedAt) {
  static DocumentResponse from(Document document) {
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
