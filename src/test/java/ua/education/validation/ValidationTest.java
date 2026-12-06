package ua.education.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.education.model.Course;
import ua.education.model.CourseLevel;
import ua.education.model.Instructor;
import ua.education.model.Student;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll static void setUp() { factory = Validation.buildDefaultValidatorFactory(); validator = factory.getValidator(); }
    @AfterAll static void tearDown() { factory.close(); }

    @Test @DisplayName("Student standard constraints report invalid fields")
    void studentStandardConstraints() {
        Student invalid = new Student("bad-id", "A", "wrong-email", LocalDate.now().plusDays(1));
        var fields = validator.validate(invalid).stream().map(v -> v.getPropertyPath().toString()).collect(java.util.stream.Collectors.toSet());
        assertTrue(fields.contains("studentId"));
        assertTrue(fields.contains("name"));
        assertTrue(fields.contains("email"));
        assertTrue(fields.contains("birthDate"));
    }

    @Test @DisplayName("Course positive price constraint rejects negative values")
    void positivePriceConstraint() {
        Course invalid = Course.of("CS-1", "Java Basics", new Instructor("I-1", "Alan Turing", "PhD"), CourseLevel.BEGINNER, -1.0);
        assertTrue(validator.validate(invalid).stream().anyMatch(v -> v.getPropertyPath().toString().equals("price")));
    }

    @Test @DisplayName("Custom course constraint checks level and price together")
    void customCrossFieldConstraint() {
        Course valid = Course.of("CS-2", "Advanced Java", new Instructor("I-1", "Alan Turing", "PhD"), CourseLevel.ADVANCED, 150.0);
        Course invalid = Course.of("CS-3", "Advanced Java Cheap", new Instructor("I-1", "Alan Turing", "PhD"), CourseLevel.ADVANCED, 50.0);
        assertTrue(validator.validate(valid).isEmpty());
        assertTrue(validator.validate(invalid).stream().anyMatch(v -> v.getMessage().contains("просунутого курсу")));
    }

    @Test @DisplayName("Not blank and not null constraints reject missing values")
    void notBlankAndNotNullConstraints() {
        Student invalidStudent = new Student("S-100", "Valid Name", "valid@example.com", null);
        assertTrue(validator.validate(invalidStudent).stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("birthDate")));
        Course invalidCourse = new Course("CS-5", "", new Instructor("I-1", "Alan Turing", "PhD"), CourseLevel.BEGINNER, null);
        var fields = validator.validate(invalidCourse).stream()
                .map(v -> v.getPropertyPath().toString()).collect(java.util.stream.Collectors.toSet());
        assertTrue(fields.contains("title"));
        assertTrue(fields.contains("price"));
    }

    @Test @DisplayName("Minimum age constraint preserves the domain age rule")
    void minimumAgeConstraint() {
        Student underage = new Student("S-101", "Young Student", "young@example.com", LocalDate.now().minusYears(10));
        assertTrue(validator.validate(underage).stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("birthDate")
                        && v.getMessage().contains("12 років")));
    }

    @Test @DisplayName("Nested instructor constraints are validated")
    void nestedInstructorValidation() {
        Course invalid = Course.of("CS-4", "Java Basics", new Instructor("I-1", "", "PhD"), CourseLevel.BEGINNER, 100.0);
        assertTrue(validator.validate(invalid).stream().anyMatch(v -> v.getPropertyPath().toString().contains("instructor.fullName")));
    }
}
