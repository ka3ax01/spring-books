package kz.learning.books.infrastructure.persistence.adapter;

import kz.learning.books.application.port.BookPersistencePort;
import kz.learning.books.domain.exception.BookNotFoundException;
import kz.learning.books.domain.model.Book;
import kz.learning.books.infrastructure.persistence.mapper.BookPersistenceMapper;
import kz.learning.books.infrastructure.persistence.repository.BookJpaRepository;
import kz.learning.books.infrastructure.persistence.entity.BookEntity;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Implements the application storage port using Spring Data JPA. */
@Repository
public class BookPersistenceAdapter implements BookPersistencePort {
    private final BookJpaRepository repository;
    private final BookPersistenceMapper mapper;

    public BookPersistenceAdapter(BookJpaRepository repository, BookPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<Book> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Book> findById(Long id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Book save(Book book) {
        return mapper.toDomain(repository.save(mapper.toEntity(book)));
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }

    @Override
    public Book setRead(Long id, boolean read) {
        BookEntity existed = repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));

        existed.setRead(read);
        return mapper.toDomain(existed);
    }
}
