package ua.restaurant.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record Customer(
        @NotBlank(message = "Номер телефону клієнта обов'язковий")
        @Pattern(regexp = "\\+?[0-9]{10,15}", message = "Номер телефону має містити від 10 до 15 цифр")
        String phone,
        @NotBlank(message = "Ім'я клієнта обов'язкове")
        @Size(min = 2, max = 60, message = "Ім'я клієнта має містити від 2 до 60 символів")
        String name,
        @NotBlank(message = "Електронна пошта клієнта обов'язкова")
        @Email(message = "Некоректний формат електронної пошти")
        String email) {
}
