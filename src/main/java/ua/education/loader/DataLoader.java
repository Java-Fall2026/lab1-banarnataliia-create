package ua.education.loader;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.exception.DuplicateIdentityException;
import ua.education.repository.GenericRepository;
import ua.education.storage.FileStorage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class DataLoader<T> {
    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);
    private final FileStorage<T> storage;
    private final Validator validator;
    private final GenericRepository<T> repository;

    public DataLoader(FileStorage<T> storage, Validator validator, GenericRepository<T> repository) {
        this.storage = storage;
        this.validator = validator;
        this.repository = repository;
    }

    public LoadResult load(Path file) {
        List<T> records;
        try {
            records = storage.load(file);
        } catch (IOException | RuntimeException exception) {
            RejectedRecord rejected = new RejectedRecord(0, "file", exception.getMessage() == null
                    ? exception.getClass().getSimpleName() : exception.getMessage());
            log.error("Could not read data file {}: {}", file, rejected.message());
            logSummary(file, 0, 0, List.of(rejected));
            return new LoadResult(0, 0, List.of(rejected));
        }
        if (records == null) {
            RejectedRecord rejected = new RejectedRecord(0, "file", "File content must be a JSON or YAML array");
            log.error("Could not read data file {}: {}", file, rejected.message());
            logSummary(file, 0, 0, List.of(rejected));
            return new LoadResult(0, 0, List.of(rejected));
        }

        List<RejectedRecord> rejected = new ArrayList<>();
        int added = 0;
        for (int index = 0; index < records.size(); index++) {
            int recordNumber = index + 1;
            T item = records.get(index);
            if (item == null) {
                rejected.add(new RejectedRecord(recordNumber, "record", "Record must not be null"));
                continue;
            }
            Set<ConstraintViolation<T>> violations = validator.validate(item);
            if (!violations.isEmpty()) {
                violations.stream()
                        .sorted((left, right) -> left.getPropertyPath().toString().compareTo(right.getPropertyPath().toString()))
                        .forEach(violation -> rejected.add(new RejectedRecord(recordNumber,
                                violation.getPropertyPath().toString(), violation.getMessage())));
                continue;
            }
            try {
                if (repository.addIfAbsent(item)) added++;
                else rejected.add(new RejectedRecord(recordNumber, "identity", "Duplicate identity"));
            } catch (DuplicateIdentityException exception) {
                rejected.add(new RejectedRecord(recordNumber, "identity", exception.getMessage()));
            } catch (IllegalArgumentException exception) {
                rejected.add(new RejectedRecord(recordNumber, "identity", exception.getMessage()));
            }
        }
        logSummary(file, records.size(), added, rejected);
        return new LoadResult(records.size(), added, rejected);
    }

    private void logSummary(Path file, int read, int added, List<RejectedRecord> rejected) {
        rejected.forEach(item -> log.warn("Rejected record {} in {}: field={}, reason={}",
                item.recordNumber(), file, item.field(), item.message()));
        long rejectedRecords = rejected.stream().map(RejectedRecord::recordNumber).distinct().count();
        log.info("Loaded {}: read={}, added={}, rejected={}", file, read, added, rejectedRecords);
    }
}
