package ua.education.loader;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.education.config.AppConfig;
import ua.education.model.Student;
import ua.education.repository.StudentRepository;
import ua.education.storage.FileStorage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class DataLoaderTest {
    @TempDir Path tempDir;
    private static ValidatorFactory factory;

    @BeforeAll static void setUp() { factory = Validation.buildDefaultValidatorFactory(); }
    @AfterAll static void tearDown() { factory.close(); }

    @Test @DisplayName("Loader adds valid records and rejects invalid records and duplicates")
    void rejectsInvalidAndDuplicate() throws Exception {
        Path file = tempDir.resolve("students.json");
        Files.writeString(file, """
                [
                  {"studentId":"S-001","name":"Valid One","email":"one@example.com","birthDate":"2001-01-01"},
                  {"studentId":"S-002","name":"A","email":"two@example.com","birthDate":"2001-01-01"},
                  {"studentId":"S-001","name":"Duplicate","email":"dup@example.com","birthDate":"2001-01-01"},
                  {"studentId":"S-003","name":"Valid Three","email":"three@example.com","birthDate":"2003-03-03"}
                ]
                """);
        StudentRepository repository = new StudentRepository();
        LoadResult result = new DataLoader<>(new FileStorage<>(Student.class), factory.getValidator(), repository).load(file);
        assertEquals(4, result.readCount());
        assertEquals(2, result.addedCount());
        assertEquals(2, result.rejectedCount());
        assertEquals(2, repository.size());
        assertTrue(result.rejected().stream().anyMatch(r -> r.field().equals("name")));
        assertTrue(result.rejected().stream().anyMatch(r -> r.field().equals("identity")));
    }

    @Test @DisplayName("Broken and missing files are returned as rejected file records")
    void brokenAndMissingFilesDoNotThrow() throws Exception {
        StudentRepository repository = new StudentRepository();
        DataLoader<Student> loader = new DataLoader<>(new FileStorage<>(Student.class), factory.getValidator(), repository);
        Path broken = tempDir.resolve("broken.json");
        Files.writeString(broken, "[{ invalid json]");
        LoadResult brokenResult = loader.load(broken);
        LoadResult missingResult = loader.load(tempDir.resolve("missing.json"));
        assertEquals(1, brokenResult.rejectedCount());
        assertEquals("file", brokenResult.rejected().get(0).field());
        assertEquals(1, missingResult.rejectedCount());
        assertEquals(0, repository.size());
    }

    @Test @DisplayName("Missing properties key includes its name in the exception")
    void missingPropertiesKey() {
        AppConfig config = new AppConfig(new Properties());
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> config.required("data.students"));
        assertTrue(exception.getMessage().contains("data.students"));
    }

    @Test @DisplayName("Empty valid data file reports zero counts")
    void emptyFile() throws Exception {
        Path file = tempDir.resolve("empty.json");
        Files.writeString(file, "[]");
        StudentRepository repository = new StudentRepository();
        LoadResult result = new DataLoader<>(new FileStorage<>(Student.class), factory.getValidator(), repository).load(file);
        assertEquals(0, result.readCount());
        assertEquals(0, result.addedCount());
        assertEquals(0, result.rejectedCount());
    }
}
