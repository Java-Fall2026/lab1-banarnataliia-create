package ua.education.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.education.exception.InvalidDataException;
import ua.education.model.*;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class StudentLoaderTest {

    private final StudentLoader loader = new StudentLoader();

    @Test
    @DisplayName("Creates a student from a valid CSV row")
    void parsesValidStudent() throws InvalidDataException {
        Student student = loader.parseLine(
                "S-1,Anna,anna@example.com,2000-01-10", 2);

        assertEquals("S-1", student.studentId());
        assertEquals("Anna", student.name());
        assertEquals("anna@example.com", student.email());
        assertEquals(LocalDate.of(2000, 1, 10), student.birthDate());
    }

    @Test
    @DisplayName("Rejects a row with an incorrect number of columns")
    void rejectsWrongColumnCount() {
        InvalidDataException exception = assertThrows(
                InvalidDataException.class,
                () -> loader.parseLine("S-1,Anna", 4));

        assertTrue(exception.getMessage().contains("Line 4"));
        assertNotNull(exception.getCause());
    }

    @Test
    @DisplayName("Rejects an invalid date and keeps its cause")
    void rejectsInvalidDate() {
        InvalidDataException exception = assertThrows(
                InvalidDataException.class,
                () -> loader.parseLine("S-1,Anna,anna@example.com,wrong-date", 5));

        assertTrue(exception.getMessage().contains("Line 5"));
        assertNotNull(exception.getCause());
    }

    @Test
    @DisplayName("Rejects a student with a blank identifier")
    void rejectsBlankStudentId() {
        InvalidDataException exception = assertThrows(
                InvalidDataException.class,
                () -> loader.parseLine(",Anna,anna@example.com,2000-01-10", 6));

        assertTrue(exception.getMessage().contains("Line 6"));
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    @Test
    @DisplayName("Normalizes the email address")
    void normalizesEmail() throws InvalidDataException {
        Student student = loader.parseLine(
                "S-2,Anna, ANNA@EXAMPLE.COM ,2000-01-10", 2);

        assertEquals("anna@example.com", student.email());
    }

    @Test
    @DisplayName("Calculates student age")
    void calculatesStudentAge() {
        Student student = new Student(
                "S-3", "Anna", "anna@example.com", LocalDate.now().minusYears(20));

        assertEquals(20, EducationUtils.studentAge(student));
    }

    @Test
    @DisplayName("Returns zero when student is null")
    void returnsZeroForNullStudent() {
        assertEquals(0, EducationUtils.studentAge(null));
    }

    @Test
    @DisplayName("Calculates completed study duration")
    void calculatesStudyDays() {
        Instructor instructor = new Instructor("I-1", "Alan Turing", "PhD");
        Student student = new Student(
                "S-4", "Anna", "anna@example.com", LocalDate.of(2000, 1, 10));
        Course course = Course.of("CS-1", "Java", instructor, CourseLevel.BEGINNER, 100);
        CourseEnrollment enrollment = new CourseEnrollment(
                student, course, LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 11), EnrollmentStatus.COMPLETED);

        assertEquals(10, EducationUtils.studyDays(enrollment));
    }
}
