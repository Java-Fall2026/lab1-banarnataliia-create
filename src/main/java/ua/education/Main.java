package ua.education;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.exception.DuplicateIdentityException;
import ua.education.model.Course;
import ua.education.model.CourseLevel;
import ua.education.model.Instructor;
import ua.education.model.Student;
import ua.education.repository.GenericRepository;
import ua.education.util.StudentLoader;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        Instructor instructor = new Instructor("INS-001", "Dr. Alan Turing", "PhD");
        Course course = Course.of("CS-101", "Java Basics", instructor, CourseLevel.BEGINNER, 150.0);
        Student sampleStudent = Student.of("S-101", "Іван Петренко", "ivan@mail.com",
                LocalDate.now().minusYears(20));

        GenericRepository<Student> studentRepository =
                new GenericRepository<>(Student.class, Student::studentId);
        GenericRepository<Instructor> instructorRepository =
                new GenericRepository<>(Instructor.class, Instructor::instructorCode);
        GenericRepository<Course> courseRepository =
                new GenericRepository<>(Course.class, Course::getCourseCode);

        System.out.println("=== Три репозиторії різних типів ===");
        studentRepository.add(sampleStudent);
        instructorRepository.add(instructor);
        courseRepository.add(course);
        System.out.println("Знайдений студент: " + studentRepository.findByIdentity("S-101").orElse(null));
        System.out.println("Відсутній студент: " + studentRepository.findByIdentity("S-999"));
        System.out.println("Знайдений викладач: " + instructorRepository.findByIdentity("INS-001"));
        System.out.println("Відсутній викладач: " + instructorRepository.findByIdentity("INS-999"));
        System.out.println("Знайдений курс: " + courseRepository.findByIdentity("CS-101"));
        System.out.println("Відсутній курс: " + courseRepository.findByIdentity("CS-999"));

        System.out.println("\n=== Наповнення репозиторію з CSV ===");
        List<Student> csvStudents = new StudentLoader().load(Path.of("data/students.csv"));
        for (Student student : csvStudents) {
            try {
                studentRepository.add(student);
            } catch (DuplicateIdentityException e) {
                System.out.println("Дублікат із CSV пропущено: " + e.getMessage());
            }
        }
        System.out.println("Кількість студентів у репозиторії: " + studentRepository.size());

        System.out.println("\n=== Різниця між add та addIfAbsent ===");
        try {
            studentRepository.add(sampleStudent);
        } catch (DuplicateIdentityException e) {
            System.out.println("add перехопив дублікат: " + e.getMessage());
        }
        System.out.println("addIfAbsent повернув: " + studentRepository.addIfAbsent(sampleStudent));
        System.out.println("Кількість після дублікатів: " + studentRepository.size());

        System.out.println("\n=== Видалення ===");
        System.out.println("Видалення наявного курсу: " + courseRepository.removeByIdentity("CS-101"));
        System.out.println("Видалення відсутнього курсу: " + courseRepository.removeByIdentity("CS-999"));

        System.out.println("\n=== Обробка помилки ===");
        try {
            studentRepository.add(null);
        } catch (IllegalArgumentException e) {
            System.out.println("Некоректний елемент відхилено: " + e.getMessage());
        }

        log.info("Main demonstration completed");
    }
}
