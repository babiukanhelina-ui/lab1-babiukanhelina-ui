package ua.restaurant.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A type-safe in-memory repository that stores objects by their extracted identity.
 *
 * @param <T> type of the stored objects
 */
public class GenericRepository<T> {

    private static final Logger LOGGER = LoggerFactory.getLogger(GenericRepository.class);

    private final Class<T> type;
    private final IdentityExtractor<T> identityExtractor;
    private final Map<String, T> elements = new LinkedHashMap<>();

    /**
     * Creates a repository for one domain type.
     *
     * @param type runtime class of the stored objects
     * @param extractor function that extracts a stable identity
     */
    public GenericRepository(Class<T> type, IdentityExtractor<T> extractor) {
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.identityExtractor = Objects.requireNonNull(extractor, "extractor must not be null");
    }

    /**
     * Adds one object. An already used identity is rejected.
     *
     * @param item object to add
     * @throws IllegalArgumentException if the item or its identity is invalid
     * @throws DuplicateIdentityException if the identity already exists
     */
    public synchronized void add(T item) {
        String identity = extractIdentity(item, "add");
        if (elements.containsKey(identity)) {
            DuplicateIdentityException exception = new DuplicateIdentityException(identity, type);
            LOGGER.warn("Duplicate identity '{}' rejected for type {}", identity, type.getSimpleName());
            throw exception;
        }

        elements.put(identity, item);
        LOGGER.info("Added {} with identity '{}'", type.getSimpleName(), identity);
    }

    /**
     * Adds an object only when its identity is not present.
     *
     * @param item object to add
     * @return true when the object was added; false when its identity already exists
     */
    public synchronized boolean addIfAbsent(T item) {
        String identity = extractIdentity(item, "addIfAbsent");
        if (elements.containsKey(identity)) {
            LOGGER.warn("Duplicate identity '{}' ignored for type {}", identity, type.getSimpleName());
            return false;
        }

        elements.put(identity, item);
        LOGGER.info("Added {} with identity '{}' using addIfAbsent",
                type.getSimpleName(), identity);
        return true;
    }

    /**
     * Adds all objects as one atomic batch. No object is added if the batch contains
     * an invalid or already stored identity.
     *
     * @param items objects to add
     * @throws IllegalArgumentException if the collection, an item, or an identity is invalid
     * @throws DuplicateIdentityException if an identity is already stored or repeated in the batch
     */
    public synchronized void addAll(Collection<? extends T> items) {
        if (items == null) {
            IllegalArgumentException exception =
                    new IllegalArgumentException("Items collection must not be null.");
            LOGGER.error("Cannot add a batch to {}: collection is null", type.getSimpleName(), exception);
            throw exception;
        }

        Map<String, T> pending = new LinkedHashMap<>();
        for (T item : items) {
            String identity = extractIdentity(item, "addAll");
            if (elements.containsKey(identity) || pending.containsKey(identity)) {
                DuplicateIdentityException exception = new DuplicateIdentityException(identity, type);
                LOGGER.warn("Duplicate identity '{}' rejected in batch for type {}",
                        identity, type.getSimpleName());
                throw exception;
            }
            pending.put(identity, item);
        }

        elements.putAll(pending);
        LOGGER.info("Added batch of {} {} item(s)", pending.size(), type.getSimpleName());
    }

    /**
     * Removes an object by its identity.
     *
     * @param identity key of the object to remove
     * @return true when an object was removed; false when the identity was not present
     */
    public synchronized boolean removeByIdentity(String identity) {
        String validIdentity = validateIdentity(identity, "remove");
        T removed = elements.remove(validIdentity);
        if (removed == null) {
            LOGGER.warn("No {} found for removal with identity '{}'",
                    type.getSimpleName(), validIdentity);
            return false;
        }

        LOGGER.info("Removed {} with identity '{}'", type.getSimpleName(), validIdentity);
        return true;
    }

    /**
     * Finds an object by its identity.
     *
     * @param identity key to search for
     * @return an Optional containing the object, or Optional.empty() when absent
     */
    public synchronized Optional<T> findByIdentity(String identity) {
        String validIdentity = validateIdentity(identity, "find");
        T item = elements.get(validIdentity);
        if (item == null) {
            LOGGER.warn("No {} found with identity '{}'", type.getSimpleName(), validIdentity);
            return Optional.empty();
        }

        LOGGER.info("Found {} with identity '{}'", type.getSimpleName(), validIdentity);
        return Optional.of(item);
    }

    /**
     * Returns a defensive copy in insertion order.
     *
     * @return a new list containing all stored objects
     */
    public synchronized List<T> findAll() {
        LOGGER.info("Returned all {} item(s) from {}", elements.size(), type.getSimpleName());
        return new ArrayList<>(elements.values());
    }

    /**
     * Returns all stored items sorted with the supplied comparator.
     *
     * @param comparator ordering used for the result
     * @return an immutable sorted snapshot of the stored items
     */
    public synchronized List<T> findAllSorted(Comparator<T> comparator) {
        Objects.requireNonNull(comparator, "comparator must not be null");
        List<T> sorted = elements.values().stream()
                .sorted(comparator)
                .toList();
        LOGGER.info("Sorted {} using a custom comparator: {} item(s)",
                type.getSimpleName(), sorted.size());
        return sorted;
    }

    /**
     * Returns all stored items sorted by their repository identity.
     *
     * @param order ascending or descending identity order
     * @return an immutable sorted snapshot of the stored items
     */
    public synchronized List<T> findAllSortedByIdentity(SortOrder order) {
        Objects.requireNonNull(order, "order must not be null");
        Comparator<Map.Entry<String, T>> comparator = Map.Entry.comparingByKey();
        if (order == SortOrder.DESC) {
            comparator = comparator.reversed();
        }

        List<T> sorted = elements.entrySet().stream()
                .sorted(comparator)
                .map(Map.Entry::getValue)
                .toList();
        LOGGER.info("Sorted {} by identity {}: {} item(s)",
                type.getSimpleName(), order, sorted.size());
        return sorted;
    }

    /**
     * Creates a single-use stream over the repository's current values.
     *
     * @return a stream backed by the repository's values view
     */
    public synchronized Stream<T> stream() {
        LOGGER.info("Created a stream for {} containing {} item(s)",
                type.getSimpleName(), elements.size());
        return new ArrayList<>(elements.values()).stream();
    }

    /**
     * Returns the number of stored objects.
     *
     * @return repository size
     */
    public synchronized int size() {
        LOGGER.info("Repository size requested for {}: {}", type.getSimpleName(), elements.size());
        return elements.size();
    }

    /**
     * Replaces an existing item with the same identity.
     *
     * @param item replacement value
     * @return true when the identity existed
     */
    public synchronized boolean replace(T item) {
        String identity = extractIdentity(item, "replace");
        if (!elements.containsKey(identity)) {
            return false;
        }
        elements.put(identity, item);
        return true;
    }

    /**
     * Returns the stable identity of an item.
     *
     * @param item item whose identity is requested
     * @return non-blank identity
     */
    public String identityOf(T item) {
        return extractIdentity(item, "identityOf");
    }

    private String extractIdentity(T item, String operation) {
        if (item == null) {
            IllegalArgumentException exception = new IllegalArgumentException("Item must not be null.");
            LOGGER.error("Cannot {} in {}: item is null", operation, type.getSimpleName(), exception);
            throw exception;
        }

        String identity;
        try {
            identity = identityExtractor.identityOf(item);
        } catch (RuntimeException exception) {
            LOGGER.error("Identity extraction failed during {} for {}",
                    operation, type.getSimpleName(), exception);
            throw exception;
        }

        return validateIdentity(identity, operation);
    }

    private String validateIdentity(String identity, String operation) {
        if (identity == null || identity.isBlank()) {
            IllegalArgumentException exception =
                    new IllegalArgumentException("Identity must not be null or blank.");
            LOGGER.error("Cannot {} in {}: identity is null or blank",
                    operation, type.getSimpleName(), exception);
            throw exception;
        }
        return identity;
    }
}
