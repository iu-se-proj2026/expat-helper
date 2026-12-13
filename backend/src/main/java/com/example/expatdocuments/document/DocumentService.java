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

/** Coordinates document metadata persistence and file storage. */
@Service
public class DocumentService {
    /** Repository used to persist document metadata. */
    private final DocumentRepository repository;
    /** Client used to access object storage. */
    private final S3Client s3Client;
    /** Bucket containing uploaded documents. */
    private final String bucket;

    DocumentService(
            final DocumentRepository documentRepository,
            final S3Client storageClient,
            @Value("${app.storage.bucket}") final String storageBucket) {
        this.repository = documentRepository;
        this.s3Client = storageClient;
        this.bucket = storageBucket;
    }

    /**
      * Lists saved document metadata.
      *
      * @implSpec Overrides must preserve the upload-time ordering.
      * @return documents ordered from newest to oldest upload time
      */
    @Transactional(readOnly = true)
    public List<DocumentResponse> list() {
        return repository.findAllByOrderByUploadedAtDesc().stream()
                .map(DocumentResponse::from)
                .toList();
    }

    /**
      * Stores an uploaded file and its metadata.
      *
      * @implSpec Overrides must store both the file and its metadata.
      * @param name display name for the document
      * @param tags tags to associate with the document
      * @param file uploaded content
      * @return metadata for the saved document
      */
    @Transactional
    public DocumentResponse upload(
            final String name, final List<String> tags, final MultipartFile file) {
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
                        name,
                        normalizeTags(tags),
                        originalFilename,
                        contentType,
                        file.getSize(),
                        storageKey);
        return DocumentResponse.from(repository.save(document));
    }

    /**
      * Updates a document's name and tags.
      *
      * @implSpec Overrides must persist both metadata values together.
      * @param id identifier of the document to update
      * @param request updated metadata
      * @return updated document metadata
      */
    @Transactional
    public DocumentResponse update(final UUID id, final DocumentMetadataRequest request) {
        Document document = findDocument(id);
        document.updateMetadata(request.name(), normalizeTags(request.tags()));
        return DocumentResponse.from(repository.save(document));
    }

    /**
      * Loads the content of a stored document.
      *
      * @implSpec Overrides must return the file associated with the requested document.
      * @param id identifier of the document to download
      * @return document metadata and file content
      */
    @Transactional(readOnly = true)
    public DownloadedDocument download(final UUID id) {
        Document document = findDocument(id);
        byte[] content =
                s3Client.getObjectAsBytes(
                                GetObjectRequest.builder()
                                        .bucket(bucket)
                                        .key(document.getStorageKey())
                                        .build())
                        .asByteArray();
        return new DownloadedDocument(document, content);
    }

    /**
      * Deletes a document and its stored file.
      *
      * @implSpec Overrides must remove both the metadata and the stored file.
      * @param id identifier of the document to delete
      */
    @Transactional
    public void delete(final UUID id) {
        Document document = findDocument(id);
        s3Client.deleteObject(
                DeleteObjectRequest.builder().bucket(bucket).key(document.getStorageKey()).build());
        repository.delete(document);
    }

    /**
      * Trims tags, drops blanks, and de-duplicates case-insensitively, keeping the first spelling.
      *
      * @param tags input tags
      * @return normalized tags
      */
    private static Set<String> normalizeTags(final List<String> tags) {
        Map<String, String> unique = new LinkedHashMap<>();
        if (tags != null) {
            for (String tag : tags) {
                if (tag == null || tag.isBlank()) {
                    continue;
                }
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

    private Document findDocument(final UUID id) {
        return repository
                .findById(id)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Document not found"));
    }

    /**
      * Document and bytes returned by a download operation.
      *
      * @param document downloaded document metadata
      * @param content downloaded file bytes
      */
    public record DownloadedDocument(Document document, byte[] content) {
    }
}
