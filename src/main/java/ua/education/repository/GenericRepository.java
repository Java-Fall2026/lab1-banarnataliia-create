package ua.education.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.exception.DuplicateIdentityException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Stores objects by their extracted unique identity.
 *
 * @param <T> the stored object type
 */
public class GenericRepository<T> {
    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final Class<T> type;
    private final IdentityExtractor<T> extractor;
    private final Map<String, T> items = new LinkedHashMap<>();

    public GenericRepository(Class<T> type, IdentityExtractor<T> extractor) {
        if (type == null || extractor == null) {
            throw new IllegalArgumentException("Type and identity extractor must not be null");
        }
        this.type = type;
        this.extractor = extractor;
    }

    public void add(T item) {
        String identity = extractIdentity(item);
        if (items.containsKey(identity)) {
            log.warn("Duplicate identity {} for {}", identity, type.getSimpleName());
            throw new DuplicateIdentityException(
                    "Identity '" + identity + "' already exists for " + type.getSimpleName());
        }
        items.put(identity, item);
        log.info("Added {} with identity {}", type.getSimpleName(), identity);
    }

    public boolean addIfAbsent(T item) {
        String identity = extractIdentity(item);
        if (items.containsKey(identity)) {
            log.warn("Duplicate identity {} for {}", identity, type.getSimpleName());
            return false;
        }
        items.put(identity, item);
        log.info("Added {} with identity {}", type.getSimpleName(), identity);
        return true;
    }

    public void addAll(Collection<? extends T> newItems) {
        if (newItems == null) {
            log.error("Cannot add a null collection to {}", type.getSimpleName());
            throw new IllegalArgumentException("Items collection must not be null");
        }
        for (T item : newItems) {
            add(item);
        }
    }

    public boolean removeByIdentity(String identity) {
        validateIdentity(identity);
        T removed = items.remove(identity);
        if (removed == null) {
            log.warn("{} with identity {} was not found for removal", type.getSimpleName(), identity);
            return false;
        }
        log.info("Removed {} with identity {}", type.getSimpleName(), identity);
        return true;
    }

    public Optional<T> findByIdentity(String identity) {
        validateIdentity(identity);
        T found = items.get(identity);
        if (found == null) {
            log.warn("{} with identity {} was not found", type.getSimpleName(), identity);
            return Optional.empty();
        }
        log.info("Found {} with identity {}", type.getSimpleName(), identity);
        return Optional.of(found);
    }

    public List<T> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(items.values()));
    }

    public int size() {
        return items.size();
    }

    private String extractIdentity(T item) {
        if (item == null) {
            log.error("Cannot add or identify a null {}", type.getSimpleName());
            throw new IllegalArgumentException("Item must not be null");
        }
        String identity = extractor.identityOf(item);
        validateIdentity(identity);
        return identity;
    }

    private void validateIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            log.error("Invalid empty identity for {}", type.getSimpleName());
            throw new IllegalArgumentException("Identity must not be null or blank");
        }
    }
}
