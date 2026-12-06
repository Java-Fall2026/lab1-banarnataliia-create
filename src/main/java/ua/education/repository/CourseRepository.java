package ua.education.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.model.Course;
import ua.education.model.CourseLevel;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class CourseRepository extends GenericRepository<Course> {
    private static final Logger log = LoggerFactory.getLogger(CourseRepository.class);

    public CourseRepository() {
        super(Course.class, Course::getCourseCode);
    }

    public List<Course> sortByPrice() {
        List<Course> result = findAllSorted(Comparator.comparingDouble(Course::getPrice));
        log.info("Course sort by price returned {} elements", result.size());
        return result;
    }

    public List<Course> sortByDifficultyThenPrice() {
        List<Course> result = findAllSorted(Comparator.comparing(Course::getDifficulty)
                .thenComparingDouble(Course::getPrice).reversed());
        log.info("Course sort by difficulty and reversed price returned {} elements", result.size());
        return result;
    }

    public List<Course> findByTitle(String text) {
        String query = text == null ? "" : text.toLowerCase();
        List<Course> result = stream().filter(course -> course.getTitle().toLowerCase().contains(query))
                .map(course -> course).distinct().sorted(Comparator.comparing(Course::getTitle)).limit(20).toList();
        logSearch("title contains '" + query + "'", result.size());
        return result;
    }

    public List<Course> findByPriceBetween(double min, double max) {
        List<Course> result = stream().filter(course -> Double.compare(course.getPrice(), min) >= 0
                        && Double.compare(course.getPrice(), max) <= 0)
                .sorted(Comparator.comparingDouble(Course::getPrice)).toList();
        logSearch("price range " + min + ".." + max, result.size());
        return result;
    }

    public List<Course> findByDifficultyAndInstructor(CourseLevel level, String instructorName) {
        List<Course> result = stream().filter(course -> course.getDifficulty() == level)
                .filter(course -> course.getInstructor().fullName().toLowerCase().contains(instructorName.toLowerCase()))
                .distinct().sorted(Comparator.comparing(Course::getCourseCode)).limit(20).toList();
        logSearch("difficulty and instructor", result.size());
        return result;
    }

    public Optional<Course> findFirstByCode(String code) {
        Optional<Course> result = stream().filter(course -> course.getCourseCode().equalsIgnoreCase(code)).findFirst();
        logSearch("course code '" + code + "'", result.stream().count());
        return result;
    }

    public Map<CourseLevel, List<Course>> groupByDifficulty() {
        return stream().collect(Collectors.groupingBy(Course::getDifficulty));
    }

    public Map<CourseLevel, Long> countByDifficulty() {
        return stream().collect(Collectors.groupingBy(Course::getDifficulty, Collectors.counting()));
    }

    public double totalPrice() {
        return stream().mapToDouble(Course::getPrice).sum();
    }

    private void logSearch(String criterion, long count) {
        if (count == 0) log.warn("Course search by {} returned no results", criterion);
        else log.info("Course search by {} found {} elements", criterion, count);
    }
}
