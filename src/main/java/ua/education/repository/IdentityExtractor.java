package ua.education.repository;

/**
 * Extracts a stable identity from an object.
 *
 * @param <T> the stored object type
 */
@FunctionalInterface
public interface IdentityExtractor<T> {
    String identityOf(T item);
}
