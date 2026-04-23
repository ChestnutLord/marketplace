package com.dimidev.marketplace.dto.user;

import jakarta.validation.constraints.*;

public record UserCreateUpdateDto(
        @NotBlank(message = "Имя обязательно")
        @Size(max = 100, message = "Имя не должно превышать 100 символов")
        String firstName,

        @NotBlank(message = "Фамилия обязательна")
        @Size(max = 100, message = "Фамилия не должна превышать 100 символов")
        String lastName,

        @NotBlank(message = "Email обязателен")
        @Email(message = "Некорректный формат email")
        @Size(max = 255, message = "Email не должен превышать 255 символов")
        String email,

        @NotBlank(message = "Телефон обязателен")
        @Size(max = 32, message = "Телефон не должен превышать 32 символа")
        @Pattern(regexp = "^\\+7\\(\\d{3}\\)\\d{3}-\\d{2}-\\d{2}$", message = "Неверный формат. Пример: +7(999)123-45-67")
        String phone
) {
}
