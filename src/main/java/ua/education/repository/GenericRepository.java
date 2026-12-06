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
import java.util.Comparator;
import java.util.stream.Stream;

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

    public synchronized void add(T item) {
        String identity = extractIdentity(item);
        if (items.containsKey(identity)) {
            log.warn("Duplicate identity {} for {}", identity, type.getSimpleName());
            throw new DuplicateIdentityException(
                    "Identity '" + identity + "' already exists for " + type.getSimpleName());
        }
        items.put(identity, item);
        log.info("Added {} with identity {}", type.getSimpleName(), identity);
    }

    public synchronized boolean addIfAbsent(T item) {
        String identity = extractIdentity(item);
        if (items.containsKey(identity)) {
            log.warn("Duplicate identity {} for {}", identity, type.getSimpleName());
            return false;
        }
        items.put(identity, item);
        log.info("Added {} with identity {}", type.getSimpleName(), identity);
        return true;
    }

    public synchronized void addAll(Collection<? extends T> newItems) {
        if (newItems == null) {
            log.error("Cannot add a null collection to {}", type.getSimpleName());
            throw new IllegalArgumentException("Items collection must not be null");
        }
        for (T item : newItems) {
            add(item);
        }
    }

    public synchronized boolean removeByIdentity(String identity) {
        validateIdentity(identity);
        T removed = items.remove(identity);
        if (removed == null) {
            log.warn("{} with identity {} was not found for removal", type.getSimpleName(), identity);
            return false;
        }
        log.info("Removed {} with identity {}", type.getSimpleName(), identity);
        return true;
    }

    public synchronized Optional<T> findByIdentity(String identity) {
        validateIdentity(identity);
        T found = items.get(identity);
        if (found == null) {
            log.warn("{} with identity {} was not found", type.getSimpleName(), identity);
            return Optional.empty();
        }
        log.info("Found {} with identity {}", type.getSimpleName(), identity);
        return Optional.of(found);
    }

    public synchronized List<T> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(items.values()));
    }

    public synchronized int size() {
        return items.size();
    }

    /** Returns a sorted snapshot of repository values. */
    public synchronized List<T> findAllSorted(Comparator<T> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("Comparator must not be null");
        }
        List<T> result = stream().sorted(comparator).toList();
        return result;
    }

    /** Returns a snapshot sorted by the repository identity. */
    public synchronized List<T> findAllSortedByIdentity(SortOrder order) {
        if (order == null) {
            throw new IllegalArgumentException("Sort order must not be null");
        }
        Comparator<T> comparator = Comparator.comparing(extractor::identityOf);
        if (order == SortOrder.DESC) {
            comparator = comparator.reversed();
        }
        List<T> result = stream().sorted(comparator).toList();
        log.info("Sorted {} items of {} by identity {}", result.size(), type.getSimpleName(), order);
        return result;
    }

    /** Returns a stream over a snapshot of repository values. */
    public synchronized Stream<T> stream() {
        return new ArrayList<>(items.values()).stream();
    }


    /** Replaces an existing item with the same identity. */
    public synchronized boolean replace(T item) {
        String identity = extractIdentity(item);
        if (!items.containsKey(identity)) return false;
        items.put(identity, item);
        return true;
    }

    /** Returns the stable identity of an item. */
    public String identityOf(T item) {
        return extractIdentity(item);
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
