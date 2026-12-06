package ua.education.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ua.education.validation.MinimumAge;

import java.time.LocalDate;

public record Student(
        @NotBlank(message = "Ідентифікатор студента не може бути порожнім")
        @Pattern(regexp = "[A-Z]{1,5}-[0-9]{1,3}", message = "Ідентифікатор має відповідати формату ABC-123")
        String studentId,
        @NotBlank(message = "Ім'я студента є обов'язковим")
        @Size(min = 2, max = 60, message = "Ім'я має містити від 2 до 60 символів")
        String name,
        @NotBlank(message = "Email є обов'язковим")
        @Email(message = "Вкажіть коректну адресу електронної пошти")
        String email,
        @NotNull(message = "Дата народження є обов'язковою")
        @Past(message = "Дата народження має бути в минулому")
        @MinimumAge(value = 12, message = "Студент має бути не молодшим за 12 років")
        LocalDate birthDate
) implements Comparable<Student> {
    public Student {
        studentId = studentId == null ? null : studentId.trim();
        name = name == null ? null : name.trim();
        email = email == null ? null : email.trim().toLowerCase();
    }

    @Override
    public int compareTo(Student other) {
        int result = studentId.compareTo(other.studentId);
        if (result != 0) return result;
        result = name.compareTo(other.name);
        if (result != 0) return result;
        result = email.compareTo(other.email);
        if (result != 0) return result;
        return birthDate.compareTo(other.birthDate);
    }

    public static Student of(String studentId, String name, String email, LocalDate birthDate) {
        return new Student(studentId, name, email, birthDate);
    }
}
