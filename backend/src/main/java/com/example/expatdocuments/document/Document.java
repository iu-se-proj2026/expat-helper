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

/** Metadata and storage details for an uploaded document. */
@Entity
@Table(name = "documents")
public class Document {
    /** Unique identifier for this document. */
    @Id
    private UUID id;

    /** User-visible document name. */
    @Column(nullable = false, length = 200)
    private String name;

    /** Tags associated with this document. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "document_tags", joinColumns = @JoinColumn(name = "document_id"))
    @Column(name = "tag", nullable = false, length = 50)
    private Set<String> tags = new LinkedHashSet<>();

    /** Original name of the uploaded file. */
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    /** Media type reported for the uploaded file. */
    @Column(name = "content_type", nullable = false, length = 150)
    private String contentType;

    /** Size of the uploaded file in bytes. */
    @Column(name = "file_size", nullable = false)
    private long fileSize;

    /** Object key used to locate the file in storage. */
    @Column(name = "storage_key", nullable = false, unique = true, length = 500)
    private String storageKey;

    /** Time at which this document was persisted. */
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    /** Required by JPA. */
    protected Document() {
    }

    Document(
            final String documentName,
            final Set<String> documentTags,
            final String uploadedFilename,
            final String uploadedContentType,
            final long uploadedFileSize,
            final String objectStorageKey) {
        this.id = UUID.randomUUID();
        this.name = documentName;
        this.tags = new LinkedHashSet<>(documentTags);
        this.originalFilename = uploadedFilename;
        this.contentType = uploadedContentType;
        this.fileSize = uploadedFileSize;
        this.storageKey = objectStorageKey;
    }

    /**
     * Sets the upload time immediately before persistence.
     *
     * @implSpec Overrides must initialize the upload time before the entity is stored.
     */
    @PrePersist
    void setUploadedAt() {
        uploadedAt = Instant.now();
    }

    /**
      * Returns this document's identifier.
      *
      * @implSpec Overrides must preserve the persisted identifier.
      * @return document identifier
      */
    public UUID getId() {
        return id;
    }

    /**
      * Returns this document's display name.
      *
      * @implSpec Overrides must return the persisted display name.
      * @return document display name
      */
    public String getName() {
        return name;
    }

    /**
      * Returns this document's tags.
      *
      * @implSpec Overrides must return the persisted tags.
      * @return document tags
      */
    public Set<String> getTags() {
        return tags;
    }

    /**
      * Returns the uploaded file's original filename.
      *
      * @implSpec Overrides must return the persisted filename.
      * @return original filename
      */
    public String getOriginalFilename() {
        return originalFilename;
    }

    /**
      * Returns the uploaded file's content type.
      *
      * @implSpec Overrides must return the persisted content type.
      * @return content type
      */
    public String getContentType() {
        return contentType;
    }

    /**
      * Returns the uploaded file size.
      *
      * @implSpec Overrides must return the persisted file size.
      * @return size in bytes
      */
    public long getFileSize() {
        return fileSize;
    }

    /**
      * Returns the storage object key.
      *
      * @implSpec Overrides must return the persisted storage key.
      * @return storage key
      */
    public String getStorageKey() {
        return storageKey;
    }

    /**
      * Returns when the document was uploaded.
      *
      * @implSpec Overrides must return the persisted upload time.
      * @return upload time
      */
    public Instant getUploadedAt() {
        return uploadedAt;
    }

    /**
     * Replaces the document's display name and tags.
     *
     * @implSpec Overrides must update both metadata fields together.
     * @param documentName new display name
     * @param documentTags replacement tags
     */
    void updateMetadata(final String documentName, final Set<String> documentTags) {
        this.name = documentName;
        this.tags.clear();
        this.tags.addAll(documentTags);
    }
}
