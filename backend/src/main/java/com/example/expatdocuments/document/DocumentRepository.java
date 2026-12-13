package com.example.expatdocuments.document;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence operations for documents. */
public interface DocumentRepository extends JpaRepository<Document, UUID> {
    /**
      * Finds all documents ordered from newest to oldest upload time.
      *
      * @return documents ordered by upload time descending
      */
    List<Document> findAllByOrderByUploadedAtDesc();
}
