package ua.restaurant.repository;

/**
 * Extracts the stable string identity of a domain object.
 *
 * @param <T> type of the stored object
 */
@FunctionalInterface
public interface IdentityExtractor<T> {

    /**
     * Returns the identity used as the repository key.
     *
     * @param item object whose identity is requested
     * @return non-null, non-blank identity
     */
    String identityOf(T item);
}
