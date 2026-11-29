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

@Validated
@RestController
@RequestMapping("/api/documents")
@Tag(name = "Documents", description = "Manage uploaded documents and their metadata")
public class DocumentController {
  private final DocumentService service;

  DocumentController(DocumentService service) {
    this.service = service;
  }

  @GetMapping
  @Operation(summary = "List documents", description = "Returns metadata for all saved documents.")
  public List<DocumentResponse> list() {
    return service.list();
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @Operation(
      summary = "Upload a document",
      description =
          "Uploads a file with a name and optional free-form tags. Repeat the tags field once per tag.")
  public DocumentResponse upload(
      @RequestParam("name") @NotBlank @Size(max = 200) String name,
      @RequestParam(name = "tags", required = false) @Size(max = 20) List<@Size(max = 50) String> tags,
      @RequestParam("file") MultipartFile file) {
    return service.upload(name, tags, file);
  }

  @PutMapping("/{id}")
  @Operation(
      summary = "Update document metadata",
      description = "Updates a document's name and tags without changing its file.")
  public DocumentResponse update(
      @PathVariable UUID id, @Valid @RequestBody DocumentMetadataRequest request) {
    return service.update(id, request);
  }

  @GetMapping("/{id}/download")
  @Operation(
      summary = "Download a document",
      description = "Returns the original file with its stored content type and filename.")
  public ResponseEntity<byte[]> download(@PathVariable UUID id) {
    DocumentService.DownloadedDocument downloaded = service.download(id);
    Document document = downloaded.document();
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(document.getContentType()))
        .contentLength(document.getFileSize())
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(document.getOriginalFilename()).build().toString())
        .body(downloaded.content());
  }

  @DeleteMapping("/{id}")
  @Operation(
      summary = "Delete a document",
      description = "Deletes the document metadata and its stored file.")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    service.delete(id);
    return ResponseEntity.noContent().build();
  }
}
