package kz.learning.books.application.port;

import kz.learning.books.domain.model.Book;

import java.util.List;
import java.util.Optional;

/**
 * Storage contract required by the application.
 * Exposes domain models without JPA or PostgreSQL implementation details.
 */
public interface BookPersistencePort {
    List<Book> findAll();
    Optional<Book> findById(Long id);
    Book save(Book book);
    void deleteById(Long id);
    Book setRead(Long id, boolean read);
}
