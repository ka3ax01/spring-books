package kz.learning.books.presentation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.learning.books.application.service.BookService;
import kz.learning.books.presentation.dto.BookRequest;
import kz.learning.books.presentation.dto.BookResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import kz.learning.books.presentation.dto.BookStatusRequest;

import java.net.URI;
import java.util.List;
import java.util.UUID;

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
    @Operation(summary = "All books")
    public List<BookResponse> all() {
        return service.findAll().stream().map(BookResponse::fromDomain).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Book by id")
    public BookResponse one(@PathVariable Long id) {
        return BookResponse.fromDomain(service.findById(id));
    }

    @PostMapping
    @Operation(summary = "Add book")
    public ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest request, @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = userId(jwt);
        BookResponse response = BookResponse.fromDomain(service.create(request.toCommand(), currentUserId));
        return ResponseEntity.created(URI.create("/api/books/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update Book")
    public BookResponse update
    (
            @PathVariable Long id,
            @Valid @RequestBody BookRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID currentUserId = userId(jwt);
        return BookResponse.fromDomain(service.update(id, request.toCommand(), currentUserId));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Update Book status")
    public BookResponse updateStatus
            (
                    @PathVariable Long id,
                    @Valid @RequestBody BookStatusRequest request,
                    @AuthenticationPrincipal Jwt jwt
            ) {
        UUID currentUserId = userId(jwt);
        return BookResponse.fromDomain(service.changeStatus(id, request.read(), currentUserId));
    }

    private static UUID userId(Jwt jwt) {
        return jwt == null ? null : UUID.fromString(jwt.getSubject());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить книгу")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = userId(jwt);
        service.delete(id, currentUserId);
        return ResponseEntity.noContent().build();
    }
}
