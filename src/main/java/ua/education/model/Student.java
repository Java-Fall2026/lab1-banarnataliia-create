package ua.education.model;
import java.time.LocalDate;
import ua.education.util.EducationUtils;
public record Student(String studentId, String name, String email, LocalDate birthDate) implements Comparable<Student> {
    public Student {
        EducationUtils.validateNotBlank(studentId, "Student ID");
        EducationUtils.validateNotBlank(name, "Student name");
        EducationUtils.validateNotBlank(email, "Student email");
        EducationUtils.validateStudentAge(birthDate);
        studentId = EducationUtils.normalizeText(studentId);
        name = EducationUtils.normalizeText(name);
        email = EducationUtils.normalizeEmail(email);
    }
    @Override
    public int compareTo(Student other) {
        int result = studentId.compareTo(other.studentId);
        if (result != 0) return result;
        result = name.compareTo(other.name);
        if (result != 0) return result;
        result = email.compareTo(other.email);
        if (result != 0) return result;
        return birthDate.compareTo(other.birthDate);
    }

    public static Student of(String studentId, String name, String email, LocalDate birthDate) {
        return new Student(studentId, name, email, birthDate);
    }
}
