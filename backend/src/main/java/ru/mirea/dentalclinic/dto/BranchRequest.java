package ru.mirea.dentalclinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BranchRequest(
        @Size(max = 20, message = "Код: не более 20 символов")
        @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Код: латинские буквы, цифры, . _ -") String code,
        @NotBlank(message = "Укажите название филиала") @Size(min = 2, max = 120, message = "Название: от 2 до 120 символов") String name,
        @NotBlank(message = "Укажите город") @Size(max = 80, message = "Город: не более 80 символов") String city,
        @NotBlank(message = "Укажите адрес") @Size(max = 200, message = "Адрес: не более 200 символов") String address,
        @Size(max = 30, message = "Телефон слишком длинный")
        @Pattern(regexp = "^$|^\\+?[0-9()\\-\\s]{5,30}$", message = "Телефон: цифры, пробелы, скобки и дефис") String phone,
        Long version) {
}
