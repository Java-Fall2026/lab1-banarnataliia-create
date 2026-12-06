package ua.education.storage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.education.model.Course;
import ua.education.model.CourseLevel;
import ua.education.model.Instructor;
import ua.education.model.Student;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageTest {
    @TempDir Path tempDir;

    @Test @DisplayName("JSON storage saves and loads records")
    void jsonRoundTrip() throws Exception {
        FileStorage<Student> storage = new FileStorage<>(Student.class);
        List<Student> source = List.of(new Student("S-101", "Anna Smith", "anna@example.com", LocalDate.parse("2002-01-10")));
        Path file = tempDir.resolve("students.json");
        storage.save(file, source);
        assertEquals(source, storage.load(file));
    }

    @Test @DisplayName("YAML storage saves and loads courses")
    void yamlRoundTrip() throws Exception {
        FileStorage<Course> storage = new FileStorage<>(Course.class);
        List<Course> source = List.of(Course.of("CS-101", "Java Basics", new Instructor("I-1", "Alan Turing", "PhD"), CourseLevel.BEGINNER, 120.50));
        Path file = tempDir.resolve("courses.yaml");
        storage.save(file, source);
        List<Course> loaded = storage.load(file);
        assertEquals(source, loaded);
        assertEquals(source.get(0).getTitle(), loaded.get(0).getTitle());
        assertEquals(source.get(0).getInstructor(), loaded.get(0).getInstructor());
        assertEquals(source.get(0).getDifficulty(), loaded.get(0).getDifficulty());
        assertEquals(source.get(0).getPrice(), loaded.get(0).getPrice());
    }

    @Test @DisplayName("Local dates are written as ISO strings")
    void isoDateIsString() throws Exception {
        Path file = tempDir.resolve("date.json");
        new FileStorage<>(Student.class).save(file, List.of(new Student("S-102", "John Doe", "john@example.com", LocalDate.parse("2001-11-02"))));
        String json = Files.readString(file);
        assertTrue(json.contains("\"2001-11-02\""));
        assertFalse(json.contains("[2001,11,2]"));
    }

    @Test @DisplayName("Unknown extension is rejected")
    void unknownExtension() {
        FileStorage<Student> storage = new FileStorage<>(Student.class);
        assertThrows(java.io.IOException.class, () -> storage.load(tempDir.resolve("data.txt")));
    }
}
