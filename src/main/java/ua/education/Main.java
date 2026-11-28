package ua.education;

import ua.education.model.*;
import ua.education.util.EducationUtils;
import ua.education.util.StudentLoader;

import java.nio.file.Path;
import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== 1. Створення об'єктів ===");
        Instructor instructor = new Instructor(
                "INS-001", "Dr. Alan Turing", "PhD in Computer Science");
        Student student1 = Student.of(
                "S-101", "Іван Петренко", "Ivan@MAIL.com",
                LocalDate.now().minusYears(20));
        Course course1 = Course.of(
                "CS-101", "Java Basics", instructor, CourseLevel.BEGINNER, 150.0);
        CourseEnrollment enrollment1 = new CourseEnrollment(
                student1, course1, LocalDate.now().minusDays(10),
                null, EnrollmentStatus.ACTIVE);

        System.out.println(instructor);
        System.out.println(student1);
        System.out.println(course1);
        System.out.println(enrollment1);

        System.out.println("\\n=== 2. Читання студентів із CSV ===");
        StudentLoader loader = new StudentLoader();
        System.out.println("Коректні студенти з data/students.csv:");
        loader.load(Path.of("data", "students.csv")).forEach(System.out::println);

        System.out.println("\\n=== 3. Спроба прочитати відсутній файл ===");
        loader.load(Path.of("data", "missing-students.csv"));

        System.out.println("\\n=== 4. Обробка трьох некоректних значень ===");
        try {
            Student.of("S-102", "Marta", "marta@mail.com",
                    LocalDate.now().minusYears(10));
        } catch (IllegalArgumentException e) {
            System.out.println("Некоректний студент: " + e.getMessage());
        }

        try {
            Course.of("CS-102", "Advanced Java", instructor,
                    CourseLevel.ADVANCED, -100.0);
        } catch (IllegalArgumentException e) {
            System.out.println("Некоректна ціна курсу: " + e.getMessage());
        }

        try {
            new CourseEnrollment(student1, course1,
                    LocalDate.now().plusDays(5), null, EnrollmentStatus.ACTIVE);
        } catch (IllegalArgumentException e) {
            System.out.println("Некоректна дата запису: " + e.getMessage());
        }

        System.out.println("\\n=== 5. Перевірка сеттера з обробкою помилки ===");
        System.out.println("Початкова ціна курсу: " + course1.getPrice());
        try {
            course1.setPrice(-50.0);
        } catch (IllegalArgumentException e) {
            System.out.println("Сеттер відхилив некоректне значення: " + e.getMessage());
        }
        System.out.println("Ціна після спроби: " + course1.getPrice());

        System.out.println("\\n=== 6. Порівняння equals() та hashCode() ===");
        Student studentCopy = Student.of(
                "S-101", "Інше ім'я", "other@mail.com",
                LocalDate.now().minusYears(25));
        System.out.println("student1 == studentCopy: " + (student1 == studentCopy));
        System.out.println("student1.equals(studentCopy): " + student1.equals(studentCopy));
        System.out.println("Однаковий hashCode(): "
                + (student1.hashCode() == studentCopy.hashCode()));

        Student student2 = Student.of(
                "S-102", "Ольга", "olga@mail.com",
                LocalDate.now().minusYears(22));
        CourseEnrollment completedEnrollment = new CourseEnrollment(
                student2, course1, LocalDate.now().minusDays(30),
                LocalDate.now().minusDays(5), EnrollmentStatus.COMPLETED);

        System.out.println("\\n=== 7. Обчислювані методи ===");
        System.out.println("Тривалість активного навчання: "
                + EducationUtils.studyDays(enrollment1) + " днів");
        System.out.println("Тривалість завершеного навчання: "
                + EducationUtils.studyDays(completedEnrollment) + " днів");
        System.out.println("Вік студента: " + EducationUtils.studentAge(student1));

        System.out.println("\\n=== 8. Вивід сутностей ===");
        System.out.println(student2);
        System.out.println(completedEnrollment);
        System.out.println("Програму завершено.");
    }
}
