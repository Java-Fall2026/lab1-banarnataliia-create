package ua.education.repository;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import org.slf4j.LoggerFactory;
import ua.education.model.Student;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Compares identity lookup in a map-backed repository and a list. */
public class SearchBenchmark {
    private static final int ITEM_COUNT = 100_000;
    private static final int MAP_SEARCHES_PER_BATCH = 10_000;
    private static final int LIST_SEARCHES_PER_BATCH = 100;
    private static final int WARMUP_ROUNDS = 20;
    private static final int MEASURE_ROUNDS = 9;
    private static volatile Object blackhole;

    public static void main(String[] args) {
        disableLogging();

        GenericRepository<Student> repository =
                new GenericRepository<>(Student.class, Student::studentId);

        for (int i = 0; i < ITEM_COUNT; i++) {
            String id = String.format("ST-%06d", i);
            repository.add(new Student(id, "Student " + i, "student" + i + "@mail.com",
                    LocalDate.of(2000, 1, 1)));
        }

        // Create the list once, before any timing starts.
        List<Student> list = repository.findAll();
        String[] identities = {"ST-000000", "ST-099999", "ST-MISSING"};
        String[] scenarios = {"First element", "Last element", "Missing element"};

        System.out.println("Items: " + ITEM_COUNT);
        System.out.println("Warm-up batches: " + WARMUP_ROUNDS
                + "; measured batches: " + MEASURE_ROUNDS);
        System.out.println("| Scenario | Map (ns/search) | List (ns/search) |");
        System.out.println("|---|---:|---:|");
        for (int i = 0; i < identities.length; i++) {
            long mapTime = measureMap(repository, identities[i]);
            long listTime = measureList(list, identities[i]);
            System.out.println("| " + scenarios[i] + " | " + mapTime + " | " + listTime + " |");
        }
    }

    private static void disableLogging() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).setLevel(Level.OFF);
        context.getLogger(GenericRepository.class).setLevel(Level.OFF);
    }

    private static long measureMap(GenericRepository<Student> repository, String identity) {
        for (int i = 0; i < WARMUP_ROUNDS; i++) {
            runMapBatch(repository, identity);
        }

        long[] times = new long[MEASURE_ROUNDS];
        for (int i = 0; i < MEASURE_ROUNDS; i++) {
            long start = System.nanoTime();
            runMapBatch(repository, identity);
            times[i] = (System.nanoTime() - start) / MAP_SEARCHES_PER_BATCH;
        }
        return median(times);
    }

    private static void runMapBatch(GenericRepository<Student> repository, String identity) {
        Optional<Student> result = Optional.empty();
        for (int i = 0; i < MAP_SEARCHES_PER_BATCH; i++) {
            result = repository.findByIdentity(identity);
        }
        blackhole = result;
    }

    private static long measureList(List<Student> items, String identity) {
        for (int i = 0; i < WARMUP_ROUNDS; i++) {
            runListBatch(items, identity);
        }

        long[] times = new long[MEASURE_ROUNDS];
        for (int i = 0; i < MEASURE_ROUNDS; i++) {
            long start = System.nanoTime();
            runListBatch(items, identity);
            times[i] = (System.nanoTime() - start) / LIST_SEARCHES_PER_BATCH;
        }
        return median(times);
    }

    private static void runListBatch(List<Student> items, String identity) {
        Optional<Student> result = Optional.empty();
        for (int i = 0; i < LIST_SEARCHES_PER_BATCH; i++) {
            result = linearSearch(items, identity, Student::studentId);
        }
        blackhole = result;
    }

    private static long median(long[] values) {
        Arrays.sort(values);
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
