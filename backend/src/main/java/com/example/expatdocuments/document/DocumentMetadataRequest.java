package com.example.expatdocuments.document;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record DocumentMetadataRequest(
    @NotBlank @Size(max = 200) String name,
    @Size(max = 20) List<@Size(max = 50) String> tags) {}
