package com.example.expatdocuments.document;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** HTTP endpoints for managing uploaded documents. */
@Validated
@RestController
@RequestMapping("/api/documents")
@Tag(name = "Documents", description = "Manage uploaded documents and their metadata")
public class DocumentController {
    /** Service handling document operations. */
    private final DocumentService service;

    DocumentController(final DocumentService documentService) {
        this.service = documentService;
    }

    /**
      * Lists saved document metadata.
      *
      * @implSpec Overrides must preserve the list endpoint's response contract.
      * @return documents ordered by upload time
      */
    @GetMapping
    @Operation(
            summary = "List documents",
            description = "Returns metadata for all saved documents.")
    public List<DocumentResponse> list() {
        return service.list();
    }

    /**
      * Uploads a document and its optional tags.
      *
      * @implSpec Overrides must preserve the upload endpoint's response contract.
      * @param name display name for the document
      * @param tags optional tags to associate with the document
      * @param file uploaded file content
      * @return metadata for the newly saved document
      */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload a document",
            description =
                    "Uploads a file with a name and optional free-form tags. "
                            + "Repeat the tags field once per tag.")
    public DocumentResponse upload(
            @RequestParam("name") @NotBlank @Size(max = 200) final String name,
            @RequestParam(name = "tags", required = false) @Size(max = 20)
                    final List<@Size(max = 50) String> tags,
            @RequestParam("file") final MultipartFile file) {
        return service.upload(name, tags, file);
    }

    /**
      * Updates a document's name and tags.
      *
      * @implSpec Overrides must preserve the metadata update endpoint's response contract.
      * @param id identifier of the document to update
      * @param request updated name and tags
      * @return updated document metadata
      */
    @PutMapping("/{id}")
    @Operation(
            summary = "Update document metadata",
            description = "Updates a document's name and tags without changing its file.")
    public DocumentResponse update(
            @PathVariable final UUID id,
            @Valid @RequestBody final DocumentMetadataRequest request) {
        return service.update(id, request);
    }

    /**
      * Downloads the original file content for a document.
      *
      * @implSpec Overrides must preserve the file download response contract.
      * @param id identifier of the document to download
      * @return file content with its stored content type and filename
      */
    @GetMapping("/{id}/download")
    @Operation(
            summary = "Download a document",
            description = "Returns the original file with its stored content type and filename.")
    public ResponseEntity<byte[]> download(@PathVariable final UUID id) {
        DocumentService.DownloadedDocument downloaded = service.download(id);
        Document document = downloaded.document();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.getContentType()))
                .contentLength(document.getFileSize())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(document.getOriginalFilename())
                                .build()
                                .toString())
                .body(downloaded.content());
    }

    /**
      * Deletes a document and its stored file.
      *
      * @implSpec Overrides must preserve the successful deletion response contract.
      * @param id identifier of the document to delete
      * @return empty response indicating successful deletion
      */
    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete a document",
            description = "Deletes the document metadata and its stored file.")
    public ResponseEntity<Void> delete(@PathVariable final UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
