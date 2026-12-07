package kz.learning.books.presentation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.learning.books.application.service.BookService;
import kz.learning.books.presentation.dto.BookRequest;
import kz.learning.books.presentation.dto.BookResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/** HTTP controller that delegates to the application layer. */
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
    public List<BookResponse> all() {
        return service.findAll().stream().map(BookResponse::fromDomain).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Книга по id")
    public BookResponse one(@PathVariable Long id) {
        return BookResponse.fromDomain(service.findById(id));
    }

    @PostMapping
    @Operation(summary = "Добавить книгу")
    public ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest request) {
        BookResponse response = BookResponse.fromDomain(service.create(request.toCommand()));
        return ResponseEntity.created(URI.create("/api/books/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Полностью обновить книгу, например отметить прочитанной")
    public BookResponse update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return BookResponse.fromDomain(service.update(id, request.toCommand()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить книгу")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
