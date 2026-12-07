package kz.learning.books.presentation.dto;

import kz.learning.books.domain.model.Book;

/** HTTP response DTO that keeps the public JSON independent of the JPA entity. */
public record BookResponse(Long id, String title, String author, boolean read) {
    public static BookResponse fromDomain(Book book) {
        return new BookResponse(book.id(), book.title(), book.author(), book.read());
    }
}
