package kz.learning.books.application.service;

import kz.learning.books.application.dto.SaveBookCommand;
import kz.learning.books.application.port.BookPersistencePort;
import kz.learning.books.domain.exception.BookNotFoundException;
import kz.learning.books.domain.exception.AccessDeniedException;
import kz.learning.books.domain.model.Book;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Application use cases access storage through a port. */
@Service
@Transactional(readOnly = true)
public class BookService {
    private final BookPersistencePort persistence;

    public BookService(BookPersistencePort persistence) {
        this.persistence = persistence;
    }

    public List<Book> findAll() {
        return persistence.findAll();
    }

    public Book findById(Long id) {
        return persistence.findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    @Transactional
    public Book create(SaveBookCommand command, UUID currentUserId) {
        return persistence.save(new Book(null, command.title(), command.author(), command.read(), currentUserId));
    }

    @Transactional
    public Book update(Long id, SaveBookCommand command, UUID currentUserId) throws AccessDeniedException {
        Book existing = findById(id);
        requireOwner(existing, currentUserId);
        return persistence.save(new Book(existing.id(), command.title(), command.author(), command.read(), existing.created_by()));
    }

    @Transactional
    public Book changeStatus(Long id, boolean read, UUID currentUserId) throws AccessDeniedException {
        Book existing = findById(id);
        requireOwner(existing, currentUserId);

        return persistence.setRead(id, read);
    }

    @Transactional
    public void delete(Long id, UUID currentUserId) {
        Book existing = findById(id);
        requireOwner(existing, currentUserId);

        persistence.deleteById(existing.id());
    }

    private static void requireOwner(Book book, UUID currentUserId) {
        // Anonymous requests in the learning profile can edit anonymous books.
        if (!Objects.equals(book.created_by(), currentUserId)) {
            throw new AccessDeniedException("Only the creator can modify this book");
        }
    }
}
