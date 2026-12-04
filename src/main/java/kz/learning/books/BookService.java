package kz.learning.books;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Сервис управляет операциями и границами транзакций. */
@Service
@Transactional(readOnly = true)
public class BookService {
    private final BookRepository repository;

    // Объект repository предоставляет Spring через конструктор.
    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    public List<Book> findAll() {
        return repository.findAll(Sort.by("id"));
    }

    public Book findById(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Книга не найдена"));
    }

    @Transactional
    public Book create(BookRequest request) {
        return repository.save(new Book(request.title(), request.author(), request.read()));
    }

    @Transactional
    public Book update(Long id, BookRequest request) {
        Book book = findById(id);
        book.update(request.title(), request.author(), request.read());
        // Hibernate сохранит изменённую entity при завершении транзакции (dirty checking).
        return book;
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findById(id));
    }
}
