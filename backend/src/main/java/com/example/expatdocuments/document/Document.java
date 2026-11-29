package com.example.expatdocuments.document;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document {
  @Id
  private UUID id;

  @Column(nullable = false, length = 200)
  private String name;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "document_tags", joinColumns = @JoinColumn(name = "document_id"))
  @Column(name = "tag", nullable = false, length = 50)
  private Set<String> tags = new LinkedHashSet<>();

  @Column(name = "original_filename", nullable = false, length = 255)
  private String originalFilename;

  @Column(name = "content_type", nullable = false, length = 150)
  private String contentType;

  @Column(name = "file_size", nullable = false)
  private long fileSize;

  @Column(name = "storage_key", nullable = false, unique = true, length = 500)
  private String storageKey;

  @Column(name = "uploaded_at", nullable = false, updatable = false)
  private Instant uploadedAt;

  protected Document() {}

  Document(
      String name,
      Set<String> tags,
      String originalFilename,
      String contentType,
      long fileSize,
      String storageKey) {
    this.id = UUID.randomUUID();
    this.name = name;
    this.tags = new LinkedHashSet<>(tags);
    this.originalFilename = originalFilename;
    this.contentType = contentType;
    this.fileSize = fileSize;
    this.storageKey = storageKey;
  }

  @PrePersist
  void setUploadedAt() {
    uploadedAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public Set<String> getTags() {
    return tags;
  }

  public String getOriginalFilename() {
    return originalFilename;
  }

  public String getContentType() {
    return contentType;
  }

  public long getFileSize() {
    return fileSize;
  }

  public String getStorageKey() {
    return storageKey;
  }

  public Instant getUploadedAt() {
    return uploadedAt;
  }

  void updateMetadata(String name, Set<String> tags) {
    this.name = name;
    this.tags.clear();
    this.tags.addAll(tags);
  }
}
