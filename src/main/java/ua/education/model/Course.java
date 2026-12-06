package ua.education.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ua.education.validation.ValidCoursePrice;

import java.time.LocalDateTime;
import java.util.Objects;

@ValidCoursePrice
public class Course implements Comparable<Course> {
    @NotBlank(message = "Код курсу не може бути порожнім")
    private final String courseCode;
    @NotBlank(message = "Назва курсу не може бути порожньою")
    @Size(min = 3, max = 100, message = "Назва курсу має містити від 3 до 100 символів")
    private final String title;
    @NotNull(message = "Викладач курсу є обов'язковим")
    @Valid
    private final Instructor instructor;
    @NotNull(message = "Рівень складності є обов'язковим")
    private final CourseLevel difficulty;
    @NotNull(message = "Вартість курсу є обов'язковою")
    @Positive(message = "Вартість курсу має бути більшою за нуль")
    private final Double price;
    private final LocalDateTime createdAt;

    @JsonCreator
    public Course(@JsonProperty("courseCode") String courseCode,
                  @JsonProperty("title") String title,
                  @JsonProperty("instructor") Instructor instructor,
                  @JsonProperty("difficulty") CourseLevel difficulty,
                  @JsonProperty("price") Double price) {
        this.courseCode = courseCode == null ? null : courseCode.trim();
        this.title = title == null ? null : title.trim();
        this.instructor = instructor;
        this.difficulty = difficulty;
        this.price = price;
        this.createdAt = LocalDateTime.now();
    }

    public static Course of(String courseCode, String title, Instructor instructor, CourseLevel difficulty, double price) {
        return new Course(courseCode, title, instructor, difficulty, price);
    }

    public String getCourseCode() { return courseCode; }
    public String getTitle() { return title; }
    public Instructor getInstructor() { return instructor; }
    public CourseLevel getDifficulty() { return difficulty; }
    public Double getPrice() { return price; }
    @JsonIgnore
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public int compareTo(Course other) { return courseCode.compareTo(other.courseCode); }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Course other)) return false;
        return Objects.equals(courseCode, other.courseCode);
    }

    @Override
    public int hashCode() { return Objects.hash(courseCode); }

    @Override
    public String toString() {
        return "Course{courseCode='" + courseCode + "', title='" + title + "', difficulty=" + difficulty + ", price=" + price + "}";
    }
}
