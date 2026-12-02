package ua.education.exception;

/**
 * Signals that an identity is already present in a repository.
 */
public class DuplicateIdentityException extends IllegalStateException {
    public DuplicateIdentityException(String message) {
        super(message);
    }
}
