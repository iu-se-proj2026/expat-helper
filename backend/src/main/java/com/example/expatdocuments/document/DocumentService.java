package com.example.expatdocuments.document;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class DocumentService {
  private final DocumentRepository repository;
  private final S3Client s3Client;
  private final String bucket;

  DocumentService(
      DocumentRepository repository,
      S3Client s3Client,
      @Value("${app.storage.bucket}") String bucket) {
    this.repository = repository;
    this.s3Client = s3Client;
    this.bucket = bucket;
  }

  @Transactional(readOnly = true)
  public List<DocumentResponse> list() {
    return repository.findAllByOrderByUploadedAtDesc().stream()
        .map(DocumentResponse::from)
        .toList();
  }

  @Transactional
  public DocumentResponse upload(String name, List<String> tags, MultipartFile file) {
    if (file.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a non-empty file");
    }

    String originalFilename = file.getOriginalFilename();
    if (originalFilename == null || originalFilename.isBlank()) {
      originalFilename = "document";
    } else {
      originalFilename = originalFilename.replace('\\', '/');
      originalFilename = originalFilename.substring(originalFilename.lastIndexOf('/') + 1);
    }

    String storageKey = UUID.randomUUID().toString();
    String contentType = file.getContentType();
    if (contentType == null || contentType.isBlank()) {
      contentType = "application/octet-stream";
    }

    try {
      s3Client.putObject(
          PutObjectRequest.builder()
              .bucket(bucket)
              .key(storageKey)
              .contentType(contentType)
              .build(),
          RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
    } catch (IOException exception) {
      throw new IllegalStateException("Could not read uploaded document", exception);
    }

    Document document =
        new Document(
            name, normalizeTags(tags), originalFilename, contentType, file.getSize(), storageKey);
    return DocumentResponse.from(repository.save(document));
  }

  @Transactional
  public DocumentResponse update(UUID id, DocumentMetadataRequest request) {
    Document document = findDocument(id);
    document.updateMetadata(request.name(), normalizeTags(request.tags()));
    return DocumentResponse.from(repository.save(document));
  }

  @Transactional(readOnly = true)
  public DownloadedDocument download(UUID id) {
    Document document = findDocument(id);
    byte[] content =
        s3Client.getObjectAsBytes(
                GetObjectRequest.builder().bucket(bucket).key(document.getStorageKey()).build())
            .asByteArray();
    return new DownloadedDocument(document, content);
  }

  @Transactional
  public void delete(UUID id) {
    Document document = findDocument(id);
    s3Client.deleteObject(
        DeleteObjectRequest.builder().bucket(bucket).key(document.getStorageKey()).build());
    repository.delete(document);
  }

  // Trims tags, drops blanks, and de-duplicates case-insensitively keeping the first spelling.
  private static Set<String> normalizeTags(List<String> tags) {
    Map<String, String> unique = new LinkedHashMap<>();
    if (tags != null) {
      for (String tag : tags) {
        if (tag == null || tag.isBlank()) continue;
        String trimmed = tag.trim();
        if (trimmed.length() > 50) {
          throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST, "Tags must be 50 characters or fewer");
        }
        unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
      }
    }
    if (unique.size() > 20) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use at most 20 tags");
    }
    return new LinkedHashSet<>(unique.values());
  }

  private Document findDocument(UUID id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
  }

  public record DownloadedDocument(Document document, byte[] content) {}
}
