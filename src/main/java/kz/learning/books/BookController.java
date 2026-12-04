package kz.learning.books;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/** Контроллер принимает HTTP-запросы и возвращает JSON. */
@RestController
@RequestMapping("/api/books")
@Tag(name = "Книги")
public class BookController {
    private final BookService service;

    public BookController(BookService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Все книги")
    public List<Book> all() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Книга по id")
    public Book one(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @Operation(summary = "Добавить книгу")
    public ResponseEntity<Book> create(@Valid @RequestBody BookRequest request) {
        Book book = service.create(request);
        return ResponseEntity.created(URI.create("/api/books/" + book.getId())).body(book);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Полностью обновить книгу, например отметить прочитанной")
    public Book update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить книгу")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
