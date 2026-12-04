package kz.learning.books;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTO: данные запроса. Пользователь не может назначить книге id. */
public record BookRequest(
        @NotBlank(message = "Название обязательно")
        @Size(max = 200, message = "Название: максимум 200 символов")
        @Schema(example = "Изучаем Java") String title,

        @NotBlank(message = "Автор обязателен")
        @Size(max = 120, message = "Автор: максимум 120 символов")
        @Schema(example = "Кэти Сьерра") String author,

        @NotNull(message = "Укажите read: true или false")
        @Schema(example = "false") Boolean read
) { }
