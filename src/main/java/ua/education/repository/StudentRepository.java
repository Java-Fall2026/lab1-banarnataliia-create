package ua.education.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.model.Student;

import java.time.LocalDate;
import java.time.Period;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class StudentRepository extends GenericRepository<Student> {
    private static final Logger log = LoggerFactory.getLogger(StudentRepository.class);

    public StudentRepository() {
        super(Student.class, Student::studentId);
    }

    public List<Student> sortByName() {
        List<Student> result = findAllSorted(Comparator.comparing(Student::name)
                .thenComparing(Student::birthDate).reversed());
        log.info("Student sort by name and birth date returned {} elements", result.size());
        return result;
    }

    public List<Student> sortByBirthDate() {
        List<Student> result = findAllSorted(Comparator.comparing(Student::birthDate));
        log.info("Student sort by birth date returned {} elements", result.size());
        return result;
    }

    public List<Student> findByName(String text) {
        String query = text == null ? "" : text.toLowerCase();
        List<Student> result = stream().filter(student -> student.name().toLowerCase().contains(query))
                .map(student -> student).distinct().sorted(Comparator.comparing(Student::name)).limit(20).toList();
        logSearch("name contains '" + query + "'", result.size());
        return result;
    }

    public List<Student> findByBirthDateBetween(LocalDate from, LocalDate to) {
        List<Student> result = stream().filter(student -> !student.birthDate().isBefore(from)
                        && !student.birthDate().isAfter(to))
                .sorted(Comparator.comparing(Student::birthDate)).toList();
        logSearch("birth date range " + from + ".." + to, result.size());
        return result;
    }

    public List<Student> findByNameAndEmailDomain(String namePart, String domain) {
        List<Student> result = stream().filter(student -> student.name().toLowerCase().contains(namePart.toLowerCase()))
                .filter(student -> student.email().toLowerCase().endsWith("@" + domain.toLowerCase()))
                .distinct().sorted(Comparator.comparing(Student::studentId)).limit(20).toList();
        logSearch("name and email domain", result.size());
        return result;
    }

    public Optional<Student> findFirstByEmail(String email) {
        Optional<Student> result = stream().filter(student -> student.email().equalsIgnoreCase(email)).findFirst();
        logSearch("email '" + email + "'", result.stream().count());
        return result;
    }

    public Map<String, List<Student>> groupByEmailDomain() {
        return stream().collect(Collectors.groupingBy(student -> student.email().substring(student.email().lastIndexOf('@') + 1)));
    }

    public Map<String, Long> countByEmailDomain() {
        return stream().collect(Collectors.groupingBy(student -> student.email().substring(student.email().lastIndexOf('@') + 1), Collectors.counting()));
    }

    public double averageAge() {
        return stream().mapToInt(student -> Period.between(student.birthDate(), LocalDate.now()).getYears())
                .average().orElse(0.0);
    }

    private void logSearch(String criterion, long count) {
        if (count == 0) log.warn("Student search by {} returned no results", criterion);
        else log.info("Student search by {} found {} elements", criterion, count);
    }
}
