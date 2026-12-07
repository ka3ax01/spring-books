package kz.learning.books.application.service;

import kz.learning.books.application.dto.SaveBookCommand;
import kz.learning.books.application.port.BookPersistencePort;
import kz.learning.books.domain.exception.BookNotFoundException;
import kz.learning.books.domain.model.Book;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
    public Book create(SaveBookCommand command) {
        return persistence.save(new Book(null, command.title(), command.author(), command.read()));
    }

    @Transactional
    public Book update(Long id, SaveBookCommand command) {
        Book existing = findById(id);
        // The domain model is not a managed JPA entity, so save it explicitly through the port.
        return persistence.save(new Book(existing.id(), command.title(), command.author(), command.read()));
    }

    @Transactional
    public void delete(Long id) {
        Book existing = findById(id);
        persistence.deleteById(existing.id());
    }
}
