package kz.learning.books;

import org.springframework.data.jpa.repository.JpaRepository;

/** Реализацию findAll, findById, save и delete создаёт Spring Data JPA. */
public interface BookRepository extends JpaRepository<Book, Long> { }
