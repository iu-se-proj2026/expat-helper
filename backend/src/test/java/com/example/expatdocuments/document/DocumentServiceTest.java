package com.example.expatdocuments.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {
  @Mock private DocumentRepository repository;
  @Mock private S3Client s3Client;

  private DocumentService service;

  @BeforeEach
  void setUp() {
    service = new DocumentService(repository, s3Client, "documents");
  }

  @Test
  void listReturnsRepositoryDocumentsAsResponses() {
    Document document =
        new Document("Passport", Set.of("visa"), "passport.pdf", "application/pdf", 10, "key");
    when(repository.findAllByOrderByUploadedAtDesc()).thenReturn(List.of(document));

    List<DocumentResponse> responses = service.list();

    assertThat(responses).containsExactly(DocumentResponse.from(document));
  }

  @Test
  void uploadStoresFileAndNormalizesMetadata() {
    byte[] content = {1, 2, 3};
    MockMultipartFile file =
        new MockMultipartFile("file", "C:\\temp\\passport.pdf", null, content);
    when(repository.save(any(Document.class))).thenAnswer(invocation -> invocation.getArgument(0));
    ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);

    DocumentResponse response =
        service.upload(
            "Passport", Arrays.asList(" Travel ", "travel", "", null, "Visa"), file);

    ArgumentCaptor<Document> documentCaptor = ArgumentCaptor.forClass(Document.class);
    verify(repository).save(documentCaptor.capture());
    Document saved = documentCaptor.getValue();
    verify(s3Client).putObject(requestCaptor.capture(), any(RequestBody.class));

    assertThat(saved.getName()).isEqualTo("Passport");
    assertThat(saved.getTags()).containsExactly("Travel", "Visa");
    assertThat(saved.getOriginalFilename()).isEqualTo("passport.pdf");
    assertThat(saved.getContentType()).isEqualTo("application/octet-stream");
    assertThat(saved.getFileSize()).isEqualTo(content.length);
    assertThat(requestCaptor.getValue().bucket()).isEqualTo("documents");
    assertThat(requestCaptor.getValue().key()).isEqualTo(saved.getStorageKey());
    assertThat(response.tags()).containsExactly("Travel", "Visa");
  }

  @Test
  void uploadRejectsEmptyFileWithoutStoringIt() {
    MockMultipartFile file =
        new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> service.upload("Empty", List.of(), file));

    assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    verify(repository, never()).save(any(Document.class));
  }

  @Test
  void updateChangesNameAndNormalizedTags() {
    UUID id = UUID.randomUUID();
    Document document =
        new Document("Old name", Set.of("old"), "file.pdf", "application/pdf", 10, "key");
    when(repository.findById(id)).thenReturn(Optional.of(document));
    when(repository.save(document)).thenReturn(document);

    DocumentResponse response =
        service.update(id, new DocumentMetadataRequest("New name", List.of(" Visa ", "visa")));

    assertThat(document.getName()).isEqualTo("New name");
    assertThat(document.getTags()).containsExactly("Visa");
    assertThat(response.name()).isEqualTo("New name");
    assertThat(response.tags()).containsExactly("Visa");
    verify(repository).save(document);
  }

  @Test
  void updateReturnsNotFoundForUnknownDocument() {
    UUID id = UUID.randomUUID();
    when(repository.findById(id)).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> service.update(id, new DocumentMetadataRequest("Name", List.of())));

    assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void downloadReturnsStoredFileContents() {
    UUID id = UUID.randomUUID();
    Document document =
        new Document("Passport", Set.of(), "passport.pdf", "application/pdf", 3, "key");
    byte[] content = {1, 2, 3};
    when(repository.findById(id)).thenReturn(Optional.of(document));
    when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
        .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), content));

    DocumentService.DownloadedDocument downloaded = service.download(id);

    assertThat(downloaded.document()).isSameAs(document);
    assertThat(downloaded.content()).containsExactly(content);
  }

  @Test
  void deleteRemovesStoredFileAndMetadata() {
    UUID id = UUID.randomUUID();
    Document document =
        new Document("Passport", Set.of(), "passport.pdf", "application/pdf", 3, "key");
    when(repository.findById(id)).thenReturn(Optional.of(document));

    service.delete(id);

    verify(s3Client).deleteObject(any(DeleteObjectRequest.class));
    verify(repository).delete(document);
  }
}
