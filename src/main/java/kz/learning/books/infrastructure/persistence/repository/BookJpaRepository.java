package kz.learning.books.infrastructure.persistence.repository;

import kz.learning.books.infrastructure.persistence.entity.BookEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository used only within the persistence layer. */
public interface BookJpaRepository extends JpaRepository<BookEntity, Long> { }
