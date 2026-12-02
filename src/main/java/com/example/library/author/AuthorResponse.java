package com.example.library.author;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AuthorResponse(
    UUID id,
    String firstName,
    String lastName,
    LocalDate birthDate,
    Instant createdAt,
    Instant updatedAt) {}
