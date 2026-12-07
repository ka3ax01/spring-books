package kz.learning.books.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kz.learning.books.application.dto.SaveBookCommand;

/** HTTP request DTO with JSON validation and Swagger examples at the system boundary. */
public record BookRequest(
        @NotBlank(message = "Название обязательно")
        @Size(max = 200, message = "Название: максимум 200 символов")
        @Schema(example = "Изучаем Java") String title,

        @NotBlank(message = "Автор обязателен")
        @Size(max = 120, message = "Автор: максимум 120 символов")
        @Schema(example = "Кэти Сьерра") String author,

        @NotNull(message = "Укажите read: true или false")
        @Schema(example = "false") Boolean read
) {
    public SaveBookCommand toCommand() {
        return new SaveBookCommand(title, author, read);
    }
}
