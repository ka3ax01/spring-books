package kz.learning.books.application.dto;

/** Input for create/update use cases, independent of the HTTP request format. */
public record SaveBookCommand(String title, String author, boolean read) { }
