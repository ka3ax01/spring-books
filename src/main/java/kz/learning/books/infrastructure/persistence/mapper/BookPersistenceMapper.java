package kz.learning.books.infrastructure.persistence.mapper;

import kz.learning.books.domain.model.Book;
import kz.learning.books.infrastructure.persistence.entity.BookEntity;
import org.springframework.stereotype.Component;

/** Explicit conversion between the domain model and the JPA entity. */
@Component
public class BookPersistenceMapper {
    public Book toDomain(BookEntity entity) {
        return new Book(entity.getId(), entity.getTitle(), entity.getAuthor(), entity.isRead(), entity.getCreatedBy());
    }

    public BookEntity toEntity(Book book) {
        return new BookEntity(book.id(), book.title(), book.author(), book.created_by(), book.read());
    }
}
