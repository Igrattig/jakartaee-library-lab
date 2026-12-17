package ru.lab.library.jms;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ru.lab.library.entity.Author;
import ru.lab.library.entity.Book;

import java.time.Instant;
import java.util.UUID;

public record Change(@NotNull UUID eventId, @NotNull Instant changedAt, @NotNull Operation operation,
                     @NotNull @Positive Long entityId, @Valid AuthorFields author, @Valid BookFields book) {
    public enum Operation { INSERT, UPDATE, DELETE }

    public record AuthorFields(@NotBlank @Size(max = 150) String fullName, @Size(max = 100) String country,
                               @Min(1000) @Max(2100) Integer birthYear) {}

    public record BookFields(@NotBlank @Size(max = 200) String title, @Size(max = 50) String genre,
                             @Min(1450) @Max(2100) Integer publishYear, @Positive Integer pages,
                             @NotNull @Positive Long authorId) {}

    static Change of(Operation operation, Author a) {
        return new Change(UUID.randomUUID(), Instant.now(), operation, a.getId(),
                new AuthorFields(a.getFullName(), a.getCountry(), a.getBirthYear()), null);
    }

    static Change of(Operation operation, Book b) {
        return new Change(UUID.randomUUID(), Instant.now(), operation, b.getId(), null,
                new BookFields(b.getTitle(), b.getGenre(), b.getPublishYear(), b.getPages(), b.getAuthor().getId()));
    }
}
