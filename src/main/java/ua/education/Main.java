package ua.education;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.config.AppConfig;
import ua.education.loader.DataLoader;
import ua.education.loader.LoadResult;
import ua.education.model.Course;
import ua.education.model.Student;
import ua.education.repository.CourseRepository;
import ua.education.repository.StudentRepository;
import ua.education.storage.FileStorage;

import java.nio.file.Path;
import java.time.LocalDate;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        AppConfig config = new AppConfig("app.properties");
        Path studentsFile = Path.of(config.required("data.students"));
        Path coursesFile = Path.of(config.required("data.courses"));
        Path brokenFile = Path.of(config.required("data.broken"));
        Path savedStudentsFile = Path.of(config.required("data.savedStudents"));

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            StudentRepository students = new StudentRepository();
            CourseRepository courses = new CourseRepository();
            DataLoader<Student> studentLoader = new DataLoader<>(new FileStorage<>(Student.class), validator, students);
            DataLoader<Course> courseLoader = new DataLoader<>(new FileStorage<>(Course.class), validator, courses);

            System.out.println("=== Завантаження студентів ===");
            printResult("Студенти", studentLoader.load(studentsFile));
            System.out.println("=== Завантаження курсів ===");
            printResult("Курси", courseLoader.load(coursesFile));
            System.out.println("=== Перевірка пошкодженого JSON ===");
            printResult("Пошкоджений файл", studentLoader.load(brokenFile));

            students.addIfAbsent(Student.of("S-099", "Test Student", "test.student@gmail.com", LocalDate.of(2003, 5, 10)));
            new FileStorage<>(Student.class).save(savedStudentsFile, students.findAll());
            StudentRepository restored = new StudentRepository();
            LoadResult restoredResult = new DataLoader<>(new FileStorage<>(Student.class), validator, restored)
                    .load(savedStudentsFile);
            System.out.println("=== Повторне завантаження збережених даних ===");
            printResult("Відновлені студенти", restoredResult);
            System.out.println("Кількість у початковому репозиторії: " + students.size());
            System.out.println("Кількість після відновлення: " + restored.size());
            System.out.println("Вміст після повторного завантаження збігається: "
                    + students.findAll().equals(restored.findAll()));
            log.info("Lab 6 demonstration completed");
        }
    }

    private static void printResult(String label, LoadResult result) {
        System.out.printf("%s: прочитано=%d, додано=%d, відкинуто=%d%n",
                label, result.readCount(), result.addedCount(), result.rejectedCount());
        result.rejected().forEach(item -> System.out.printf("Відкинуто запис №%d, поле %s: %s%n",
                item.recordNumber(), item.field(), item.message()));
    }
}
