package ua.restaurant.repository;

import java.io.Serial;

/**
 * Signals an attempt to store an object whose identity already exists.
 */
public final class DuplicateIdentityException extends IllegalStateException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates an exception containing the duplicated identity and domain type.
     *
     * @param identity duplicated identity
     * @param type class of the repository elements
     */
    public DuplicateIdentityException(String identity, Class<?> type) {
        super("Duplicate identity '" + identity + "' for type " + type.getSimpleName());
    }
}
