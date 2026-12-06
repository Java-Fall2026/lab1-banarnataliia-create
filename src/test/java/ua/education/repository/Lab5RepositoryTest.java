package ua.education.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.education.model.*;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class Lab5RepositoryTest {
    private final Instructor alan = new Instructor("I-1", "Alan Turing", "PhD");
    private Student student(String id, String name, String email, int age) {
        return Student.of(id, name, email, LocalDate.now().minusYears(age));
    }
    private Course course(String code, String title, double price, CourseLevel level) {
        return Course.of(code, title, alan, level, price);
    }

    @Test @DisplayName("Natural student order is based on a consistent comparison")
    void naturalStudentOrder() {
        List<Student> values = new ArrayList<>(List.of(student("S-2", "B", "b@x.com", 20), student("S-1", "A", "a@x.com", 21)));
        Collections.sort(values);
        assertEquals(List.of("S-1", "S-2"), values.stream().map(Student::studentId).toList());
        Student same = student("S-1", "A", "a@x.com", 21);
        assertEquals(0, values.get(0).compareTo(same));
        assertEquals(values.get(0), same);
    }

    @Test @DisplayName("Natural course order follows course code")
    void naturalCourseOrder() {
        CourseRepository repository = new CourseRepository(); repository.add(course("B", "B", 2, CourseLevel.BEGINNER)); repository.add(course("A", "A", 1, CourseLevel.BEGINNER));
        assertEquals("A", repository.findAllSorted(Comparator.naturalOrder()).get(0).getCourseCode());
    }

    @Test @DisplayName("Multilevel comparator sorts by its secondary key")
    void multilevelComparator() {
        CourseRepository repository = new CourseRepository(); repository.add(course("A", "A", 100.20, CourseLevel.BEGINNER)); repository.add(course("B", "B", 100.80, CourseLevel.BEGINNER));
        assertEquals("B", repository.sortByDifficultyThenPrice().get(0).getCourseCode());
    }

    @Test @DisplayName("Identity ascending and descending orders are reversed")
    void identityOrders() {
        StudentRepository repository = new StudentRepository(); repository.add(student("A", "A", "a@x.com", 20)); repository.add(student("B", "B", "b@x.com", 20));
        List<String> asc = repository.findAllSortedByIdentity(SortOrder.ASC).stream().map(Student::studentId).toList();
        List<String> desc = repository.findAllSortedByIdentity(SortOrder.DESC).stream().map(Student::studentId).toList();
        assertEquals(List.of("A", "B"), asc); assertEquals(List.of("B", "A"), desc);
    }

    @Test @DisplayName("Fractional prices are compared without truncation")
    void fractionalPrices() {
        CourseRepository repository = new CourseRepository(); repository.add(course("A", "A", 10.10, CourseLevel.BEGINNER)); repository.add(course("B", "B", 10.20, CourseLevel.BEGINNER));
        assertEquals(List.of("A", "B"), repository.sortByPrice().stream().map(Course::getCourseCode).toList());
    }

    @Test @DisplayName("TreeSet treats comparator-equal objects as duplicates")
    void treeSetComparatorContract() {
        TreeSet<Course> set = new TreeSet<>(Comparator.comparing(Course::getTitle));
        set.add(course("A", "Same", 10, CourseLevel.BEGINNER)); set.add(course("B", "Same", 20, CourseLevel.ADVANCED));
        assertEquals(1, set.size());
    }

    @Test @DisplayName("Student searches return matching results")
    void studentSearches() {
        StudentRepository repository = new StudentRepository(); repository.add(student("A", "Anna", "a@gmail.com", 20)); repository.add(student("B", "Bob", "b@mail.com", 22));
        assertEquals(1, repository.findByName("ann").size());
        assertEquals(1, repository.findByBirthDateBetween(LocalDate.now().minusYears(21), LocalDate.now().minusYears(19)).size());
        assertEquals(1, repository.findByNameAndEmailDomain("Anna", "gmail.com").size());
    }

    @Test @DisplayName("Course searches enforce range boundaries and both conditions")
    void courseSearches() {
        CourseRepository repository = new CourseRepository(); repository.add(course("A", "Java", 10.10, CourseLevel.BEGINNER)); repository.add(course("B", "Java Pro", 10.20, CourseLevel.ADVANCED));
        assertEquals(1, repository.findByPriceBetween(10.15, 10.25).size());
        assertTrue(repository.findByPriceBetween(10.21, 10.25).isEmpty());
        assertEquals(1, repository.findByDifficultyAndInstructor(CourseLevel.BEGINNER, "Alan").size());
        assertTrue(repository.findByDifficultyAndInstructor(CourseLevel.ADVANCED, "Nobody").isEmpty());
    }

    @Test @DisplayName("Single search returns Optional.empty when not found")
    void optionalEmpty() {
        assertTrue(new StudentRepository().findFirstByEmail("missing@x.com").isEmpty());
        assertTrue(new CourseRepository().findFirstByCode("missing").isEmpty());
    }

    @Test @DisplayName("Grouping returns expected groups and counts")
    void grouping() {
        StudentRepository repository = new StudentRepository(); repository.add(student("A", "A", "a@gmail.com", 20)); repository.add(student("B", "B", "b@gmail.com", 21)); repository.add(student("C", "C", "c@mail.com", 22));
        assertEquals(2, repository.groupByEmailDomain().size()); assertEquals(2L, repository.countByEmailDomain().get("gmail.com"));
    }

    @Test @DisplayName("Aggregations on empty repositories return zero")
    void emptyAggregation() {
        assertEquals(0.0, new StudentRepository().averageAge()); assertEquals(0.0, new CourseRepository().totalPrice());
    }

    @Test @DisplayName("A stream cannot be reused after a terminal operation")
    void streamCannotBeReused() {
        StudentRepository repository = new StudentRepository(); repository.add(student("A", "A", "a@x.com", 20));
        var stream = repository.stream(); stream.count(); assertThrows(IllegalStateException.class, stream::count);
    }
}
