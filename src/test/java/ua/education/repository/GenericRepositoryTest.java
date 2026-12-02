package ua.education.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.education.exception.DuplicateIdentityException;
import ua.education.model.Instructor;
import ua.education.model.Student;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GenericRepositoryTest {
    private Student student(String id) {
        return new Student(id, "Test Student", id.toLowerCase() + "@mail.com",
                LocalDate.now().minusYears(20));
    }

    @Test
    @DisplayName("Add and find returns the stored element")
    void addAndFind() {
        GenericRepository<Student> repository =
                new GenericRepository<>(Student.class, Student::studentId);
        Student student = student("S-1");
        repository.add(student);
        assertEquals(student, repository.findByIdentity("S-1").orElseThrow());
    }

    @Test
    @DisplayName("Missing identity returns an empty optional")
    void missingIdentityReturnsEmpty() {
        GenericRepository<Student> repository =
                new GenericRepository<>(Student.class, Student::studentId);
        assertTrue(repository.findByIdentity("missing").isEmpty());
    }

    @Test
    @DisplayName("Adding a duplicate identity throws an exception")
    void duplicateAddThrows() {
        GenericRepository<Student> repository =
                new GenericRepository<>(Student.class, Student::studentId);
        repository.add(student("S-1"));
        DuplicateIdentityException exception = assertThrows(DuplicateIdentityException.class,
                () -> repository.add(student("S-1")));
        assertTrue(exception.getMessage().contains("S-1"));
        assertTrue(exception.getMessage().contains("Student"));
    }

    @Test
    @DisplayName("Add if absent does not change the repository for a duplicate")
    void addIfAbsentReturnsFalse() {
        GenericRepository<Student> repository =
                new GenericRepository<>(Student.class, Student::studentId);
        repository.add(student("S-1"));
        assertFalse(repository.addIfAbsent(student("S-1")));
        assertEquals(1, repository.size());
    }

    @Test
    @DisplayName("Remove returns true for an existing identity and false otherwise")
    void removeExistingAndMissing() {
        GenericRepository<Student> repository =
                new GenericRepository<>(Student.class, Student::studentId);
        repository.add(student("S-1"));
        assertTrue(repository.removeByIdentity("S-1"));
        assertFalse(repository.removeByIdentity("S-1"));
    }

    @Test
    @DisplayName("The result of find all cannot be modified")
    void findAllIsUnmodifiable() {
        GenericRepository<Student> repository =
                new GenericRepository<>(Student.class, Student::studentId);
        repository.add(student("S-1"));
        List<Student> result = repository.findAll();
        assertThrows(UnsupportedOperationException.class, result::clear);
        assertEquals(1, repository.size());
    }

    @Test
    @DisplayName("The generic repository supports different object types")
    void supportsDifferentTypes() {
        GenericRepository<Student> students =
                new GenericRepository<>(Student.class, Student::studentId);
        GenericRepository<Instructor> instructors =
                new GenericRepository<>(Instructor.class, Instructor::instructorCode);
        Student student = student("S-1");
        Instructor instructor = new Instructor("I-1", "Instructor Name", "PhD");
        students.add(student);
        instructors.add(instructor);
        assertEquals(student, students.findByIdentity("S-1").orElseThrow());
        assertEquals(instructor, instructors.findByIdentity("I-1").orElseThrow());
    }

    @Test
    @DisplayName("Null items and blank identities are rejected")
    void invalidItemsAreRejected() {
        GenericRepository<String> repository =
                new GenericRepository<>(String.class, value -> value);
        assertThrows(IllegalArgumentException.class, () -> repository.add(null));
        assertThrows(IllegalArgumentException.class, () -> repository.add(" "));
    }
}
