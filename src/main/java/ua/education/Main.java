package ua.education;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.model.*;
import ua.education.repository.*;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.TreeSet;
import java.util.stream.Stream;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        Instructor instructor = new Instructor("INS-001", "Dr. Alan Turing", "PhD");
        Instructor secondInstructor = new Instructor("INS-002", "Grace Hopper", "PhD");
        StudentRepository students = new StudentRepository();
        CourseRepository courses = new CourseRepository();

        students.add(Student.of("S-103", "Олена Коваль", "olena@gmail.com", LocalDate.now().minusYears(21)));
        students.add(Student.of("S-101", "Іван Петренко", "ivan@mail.com", LocalDate.now().minusYears(20)));
        students.add(Student.of("S-102", "Марія Іваненко", "maria@gmail.com", LocalDate.now().minusYears(22)));
        courses.add(Course.of("CS-101", "Java Basics", instructor, CourseLevel.BEGINNER, 150.50));
        courses.add(Course.of("CS-102", "Advanced Java", secondInstructor, CourseLevel.ADVANCED, 250.75));
        courses.add(Course.of("DB-101", "Database Basics", instructor, CourseLevel.BEGINNER, 150.25));

        System.out.println("=== Природний порядок ===");
        var naturallySortedStudents = students.findAllSorted(Comparator.naturalOrder());
        var naturallySortedCourses = courses.findAllSorted(Comparator.naturalOrder());
        log.info("Student natural-order sort returned {} elements", naturallySortedStudents.size());
        log.info("Course natural-order sort returned {} elements", naturallySortedCourses.size());
        System.out.println(naturallySortedStudents);
        System.out.println(naturallySortedCourses);
        System.out.println("=== Сортування за критеріями ===");
        System.out.println(students.sortByName());
        System.out.println(students.sortByBirthDate());
        System.out.println(courses.sortByPrice());
        System.out.println(courses.sortByDifficultyThenPrice());
        System.out.println("=== Сортування за identity ===");
        System.out.println(students.findAllSortedByIdentity(SortOrder.ASC));
        System.out.println(students.findAllSortedByIdentity(SortOrder.DESC));

        System.out.println("=== TreeSet із компаратором ===");
        TreeSet<Course> byTitle = new TreeSet<>(Comparator.comparing(Course::getTitle));
        byTitle.add(Course.of("X-1", "Same title", instructor, CourseLevel.BEGINNER, 10.0));
        byTitle.add(Course.of("X-2", "Same title", secondInstructor, CourseLevel.ADVANCED, 20.0));
        System.out.println("Різних об'єктів додано: 2, елементів у TreeSet: " + byTitle.size());

        System.out.println("=== Пошук студентів ===");
        System.out.println(students.findByName("Іван"));
        System.out.println(students.findByBirthDateBetween(LocalDate.now().minusYears(23), LocalDate.now().minusYears(19)));
        System.out.println(students.findByNameAndEmailDomain("Олена", "gmail.com"));
        System.out.println(students.findFirstByEmail("missing@mail.com").orElse(null));
        System.out.println("=== Пошук курсів ===");
        System.out.println(courses.findByTitle("Java"));
        System.out.println(courses.findByPriceBetween(150.30, 251.0));
        System.out.println(courses.findByDifficultyAndInstructor(CourseLevel.BEGINNER, "Alan"));
        System.out.println(courses.findFirstByCode("UNKNOWN").orElse(null));

        System.out.println("=== Групування й агрегація ===");
        System.out.println(students.groupByEmailDomain());
        System.out.println(students.countByEmailDomain());
        System.out.println("Середній вік: " + students.averageAge());
        System.out.println(courses.groupByDifficulty());
        System.out.println(courses.countByDifficulty());
        System.out.println("Загальна вартість курсів: " + courses.totalPrice());

        System.out.println("=== Одноразовість стріму ===");
        Stream<Student> oneUse = students.stream();
        System.out.println("Перший прохід, кількість: " + oneUse.count());
        try {
            oneUse.count();
        } catch (IllegalStateException exception) {
            log.warn("Повторне використання стріму неможливе: {}", exception.getMessage());
            System.out.println("Повторне використання стріму перехоплено.");
        }
        log.info("Демонстрацію лабораторної роботи №5 завершено");
    }
}
