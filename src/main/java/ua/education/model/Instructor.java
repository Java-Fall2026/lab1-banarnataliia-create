package ua.education.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Instructor(
        @NotBlank(message = "Код викладача не може бути порожнім") String instructorCode,
        @NotBlank(message = "Ім'я викладача не може бути порожнім")
        @Size(min = 2, max = 80, message = "Ім'я викладача має містити від 2 до 80 символів") String fullName,
        @NotBlank(message = "Науковий ступінь не може бути порожнім") String degree
) {
    public Instructor {
        instructorCode = instructorCode == null ? null : instructorCode.trim();
        fullName = fullName == null ? null : fullName.trim();
        degree = degree == null ? null : degree.trim();
    }
}
