package kz.learning.books.presentation.dto;

import jakarta.validation.constraints.NotNull;

public record BookStatusRequest(@NotNull Boolean read) { }
