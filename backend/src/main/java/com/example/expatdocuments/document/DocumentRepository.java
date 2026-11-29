package com.example.expatdocuments.document;

import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
  List<Document> findAllByOrderByUploadedAtDesc();
}
