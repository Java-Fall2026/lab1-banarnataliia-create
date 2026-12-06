package ua.education.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import ua.education.exception.InvalidDataException;
import ua.education.model.Student;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads students from a UTF-8 CSV file.
 */
public class StudentLoader {

    private static final Logger log = LoggerFactory.getLogger(StudentLoader.class);
    private static final ValidatorFactory VALIDATOR_FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = VALIDATOR_FACTORY.getValidator();

    public List<Student> load(Path path) {
        List<Student> students = new ArrayList<>();
        int lineNumber = 0;

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line = reader.readLine();
            lineNumber++;

            if (line == null || !line.equals("studentId,name,email,birthDate")) {
                throw new InvalidDataException("Line 1: invalid or missing CSV header");
            }

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    students.add(parseLine(line, lineNumber));
                } catch (InvalidDataException e) {
                    log.warn("Skipping invalid CSV row: {}", e.getMessage());
                }
            }

            log.info("Loaded {} students", students.size());
        } catch (NoSuchFileException e) {
            log.error("CSV file does not exist: {}", path, e);
        } catch (IOException | SecurityException e) {
            log.error("Could not read CSV file: {}", path, e);
        } catch (InvalidDataException e) {
            log.error("CSV file has invalid structure: {}", e.getMessage(), e);
        } finally {
            log.info("Finished processing CSV file: {}", path);
        }

        return students;
    }

    /**
     * Converts one CSV row into a student.
     *
     * @param line CSV row without quotes
     * @param lineNumber one-based line number in the file
     * @return parsed student
     * @throws InvalidDataException when the row cannot be converted
     */
    public Student parseLine(String line, int lineNumber) throws InvalidDataException {
        try {
            String[] values = line.split(",", -1);
            if (values.length != 4) {
                throw new IllegalArgumentException("Expected 4 columns");
            }

            LocalDate birthDate = LocalDate.parse(values[3].trim());
            Student student = new Student(values[0], values[1], values[2], birthDate);
            String violations = VALIDATOR.validate(student).stream()
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .sorted()
                    .collect(java.util.stream.Collectors.joining("; "));
            if (!violations.isEmpty()) throw new IllegalArgumentException(violations);
            return student;
        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new InvalidDataException("Line " + lineNumber + ": " + e.getMessage(), e);
        }
    }
}
