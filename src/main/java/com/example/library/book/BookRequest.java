package com.example.library.book;

import com.example.library.common.validation.Isbn;
import com.example.library.common.validation.PastOrPresentYear;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Corps de création (POST) et de remplacement complet (PUT) d'un livre. */
public record BookRequest(
    @NotBlank @Size(max = 255) String title,
    @NotBlank @Isbn String isbn,
    @Min(1450) @PastOrPresentYear @Nullable Integer publicationYear,
    @NotNull UUID authorId) {}
