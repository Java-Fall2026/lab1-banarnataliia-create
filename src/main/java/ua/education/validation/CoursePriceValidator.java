package ua.education.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.education.model.Course;
import ua.education.model.CourseLevel;

public class CoursePriceValidator implements ConstraintValidator<ValidCoursePrice, Course> {
    @Override
    public boolean isValid(Course course, ConstraintValidatorContext context) {
        if (course == null || course.getDifficulty() == null || course.getPrice() == null) return true;
        boolean valid = course.getDifficulty() != CourseLevel.ADVANCED || course.getPrice() >= 100.0;
        if (!valid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("price")
                    .addConstraintViolation();
        }
        return valid;
    }
}
