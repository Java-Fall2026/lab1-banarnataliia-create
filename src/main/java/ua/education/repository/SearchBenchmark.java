package ua.education.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ua.education.model.Student;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Compares identity lookup in a map-backed repository and a list.
 */
public class SearchBenchmark {
    private static final int ITEM_COUNT = 100_000;
    private static final int WARMUP_ROUNDS = 5;
    private static final int MEASURE_ROUNDS = 7;

    public static void main(String[] args) {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        context.getLogger(GenericRepository.class).setLevel(Level.WARN);

        GenericRepository<Student> repository =
                new GenericRepository<>(Student.class, Student::studentId);

        for (int i = 0; i < ITEM_COUNT; i++) {
            String id = String.format("ST-%06d", i);
            repository.add(new Student(id, "Student " + i, "student" + i + "@mail.com",
                    LocalDate.now().minusYears(20)));
        }

        List<Student> list = repository.findAll();
        String[] identities = {"ST-000000", "ST-099999", "ST-MISSING"};
        String[] scenarios = {"First element", "Last element", "Missing element"};

        System.out.println("| Scenario | Map median (ns) | List median (ns) |");
        System.out.println("|---|---:|---:|");
        for (int i = 0; i < identities.length; i++) {
            long mapTime = measureMap(repository, identities[i]);
            long listTime = measureList(list, identities[i]);
            System.out.println("| " + scenarios[i] + " | " + mapTime + " | " + listTime + " |");
        }
    }

    private static long measureMap(GenericRepository<Student> repository, String identity) {
        for (int i = 0; i < WARMUP_ROUNDS; i++) {
            repository.findByIdentity(identity);
        }
        long[] times = new long[MEASURE_ROUNDS];
        for (int i = 0; i < MEASURE_ROUNDS; i++) {
            long start = System.nanoTime();
            repository.findByIdentity(identity);
            times[i] = System.nanoTime() - start;
        }
        return median(times);
    }

    private static long measureList(List<Student> items, String identity) {
        for (int i = 0; i < WARMUP_ROUNDS; i++) {
            linearSearch(items, identity, Student::studentId);
        }
        long[] times = new long[MEASURE_ROUNDS];
        for (int i = 0; i < MEASURE_ROUNDS; i++) {
            long start = System.nanoTime();
            linearSearch(items, identity, Student::studentId);
            times[i] = System.nanoTime() - start;
        }
        return median(times);
    }

    private static long median(long[] values) {
        java.util.Arrays.sort(values);
        return values[values.length / 2];
    }

    private static <E> Optional<E> linearSearch(
            List<E> items, String identity, IdentityExtractor<E> extractor) {
        for (E item : items) {
            if (identity.equals(extractor.identityOf(item))) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }
}
