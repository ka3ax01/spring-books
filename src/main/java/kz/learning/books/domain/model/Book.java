package kz.learning.books.domain.model;

import java.util.UUID;

/**
 * Domain model: book data, independent of HTTP, Spring, and storage technology.
 * id == null means a new book that has not been saved yet.
 */
public record Book(Long id, String title, String author, boolean read, UUID created_by) { }
