package ua.restaurant.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;

import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Domain repository for restaurant tables.
 */
public class RestaurantTableRepository extends GenericRepository<RestaurantTable> {

    private static final Logger LOGGER = LoggerFactory.getLogger(RestaurantTableRepository.class);

    /**
     * Creates a repository that identifies tables by their table number.
     */
    public RestaurantTableRepository() {
        super(RestaurantTable.class, RestaurantTable::identity);
    }

    /**
     * Returns tables in their natural order.
     *
     * @return tables ordered by table number, capacity, and zone
     */
    public List<RestaurantTable> sortByNaturalOrder() {
        List<RestaurantTable> result = findAllSorted(Comparator.naturalOrder());
        LOGGER.info("Sorted restaurant tables by natural order: {} result(s)", result.size());
        return result;
    }

    /**
     * Sorts tables by capacity in ascending order.
     *
     * @return tables ordered by capacity and then table number
     */
    public List<RestaurantTable> sortByCapacityAscending() {
        Comparator<RestaurantTable> comparator = Comparator
                .comparingInt(RestaurantTable::capacity)
                .thenComparingInt(RestaurantTable::tableNumber);
        List<RestaurantTable> result = findAllSorted(comparator);
        LOGGER.info("Sorted restaurant tables by capacity ASC: {} result(s)", result.size());
        return result;
    }

    /**
     * Sorts tables by descending capacity, then by descending zone and table number.
     *
     * @return tables in the requested multi-level order
     */
    public List<RestaurantTable> sortByCapacityDescendingThenZone() {
        Comparator<RestaurantTable> comparator = Comparator
                .comparingInt(RestaurantTable::capacity)
                .reversed()
                .thenComparing(Comparator.comparing(RestaurantTable::zone).reversed())
                .thenComparingInt(RestaurantTable::tableNumber);
        List<RestaurantTable> result = findAllSorted(comparator);
        LOGGER.info("Sorted restaurant tables by capacity DESC, then zone DESC: {} result(s)",
                result.size());
        return result;
    }

    /**
     * Finds tables whose zone name or display name contains the supplied text.
     *
     * @param zoneText text to find in the zone name
     * @param limit maximum number of results
     * @return matching tables in natural order
     */
    public List<RestaurantTable> findByZoneName(String zoneText, int limit) {
        String query = requireText(zoneText, "zoneText").toLowerCase(java.util.Locale.ROOT);
        requireLimit(limit);
        List<RestaurantTable> result = stream()
                .filter(table -> table.zone().name().toLowerCase(java.util.Locale.ROOT).contains(query)
                        || table.zone().getDisplayName().toLowerCase(java.util.Locale.ROOT).contains(query))
                .sorted()
                .distinct()
                .limit(limit)
                .toList();
        logSearch("zone name contains '" + zoneText + "'", result.size());
        return result;
    }

    /**
     * Finds tables whose capacity is inside the inclusive range.
     *
     * @param minimumCapacity lower inclusive bound
     * @param maximumCapacity upper inclusive bound
     * @param limit maximum number of results
     * @return matching tables ordered by capacity
     */
    public List<RestaurantTable> findByCapacityRange(
            int minimumCapacity, int maximumCapacity, int limit) {
        if (minimumCapacity < 1 || maximumCapacity < minimumCapacity) {
            throw new IllegalArgumentException("Capacity range must be positive and ordered.");
        }
        requireLimit(limit);
        List<RestaurantTable> result = stream()
                .filter(table -> table.capacity() >= minimumCapacity
                        && table.capacity() <= maximumCapacity)
                .sorted(Comparator.comparingInt(RestaurantTable::capacity)
                        .thenComparingInt(RestaurantTable::tableNumber))
                .distinct()
                .limit(limit)
                .toList();
        logSearch("capacity range [" + minimumCapacity + ", " + maximumCapacity + "]", result.size());
        return result;
    }

    /**
     * Finds tables matching both the requested zone and minimum capacity.
     *
     * @param zone required table zone
     * @param minimumCapacity minimum number of seats
     * @param limit maximum number of results
     * @return tables satisfying both conditions
     */
    public List<RestaurantTable> findByZoneAndMinimumCapacity(
            TableZone zone, int minimumCapacity, int limit) {
        Objects.requireNonNull(zone, "zone must not be null");
        if (minimumCapacity < 1) {
            throw new IllegalArgumentException("Minimum capacity must be positive.");
        }
        requireLimit(limit);
        List<RestaurantTable> result = stream()
                .filter(table -> table.zone() == zone && table.capacity() >= minimumCapacity)
                .sorted(Comparator.comparingInt(RestaurantTable::capacity)
                        .thenComparingInt(RestaurantTable::tableNumber))
                .distinct()
                .limit(limit)
                .toList();
        logSearch("zone " + zone + " and minimum capacity " + minimumCapacity, result.size());
        return result;
    }

    /**
     * Returns table numbers in a zone, illustrating a projection in the stream pipeline.
     *
     * @param zone zone to filter
     * @param limit maximum number of table numbers
     * @return distinct table numbers in ascending order
     */
    public List<Integer> findTableNumbersByZone(TableZone zone, int limit) {
        Objects.requireNonNull(zone, "zone must not be null");
        requireLimit(limit);
        List<Integer> result = stream()
                .filter(table -> table.zone() == zone)
                .map(RestaurantTable::tableNumber)
                .distinct()
                .sorted()
                .limit(limit)
                .toList();
        logSearch("table numbers in zone " + zone, result.size());
        return result;
    }

    /**
     * Finds the first table with the supplied number.
     *
     * @param tableNumber table number to find
     * @return the first matching table, or an empty optional
     */
    public Optional<RestaurantTable> findFirstByTableNumber(int tableNumber) {
        Optional<RestaurantTable> result = stream()
                .filter(table -> table.tableNumber() == tableNumber)
                .sorted()
                .findFirst();
        logOptionalSearch("table number " + tableNumber, result.isEmpty());
        return result;
    }

    /**
     * Groups all tables by their zone.
     *
     * @return a map from zone to the tables in that zone
     */
    public Map<TableZone, List<RestaurantTable>> groupByZone() {
        Map<TableZone, List<RestaurantTable>> result = stream()
                .collect(Collectors.groupingBy(RestaurantTable::zone));
        LOGGER.info("Grouped restaurant tables by zone: {} group(s)", result.size());
        return result;
    }

    /**
     * Counts the tables in each zone.
     *
     * @return a map from zone to table count
     */
    public Map<TableZone, Long> countByZone() {
        Map<TableZone, Long> result = stream()
                .collect(Collectors.groupingBy(RestaurantTable::zone, Collectors.counting()));
        LOGGER.info("Counted restaurant tables by zone: {} group(s)", result.size());
        return result;
    }

    /**
     * Calculates summary statistics for table capacities.
     *
     * @return capacity statistics, including zero-valued statistics for an empty repository
     */
    public IntSummaryStatistics capacityStatistics() {
        IntSummaryStatistics result = stream()
                .mapToInt(RestaurantTable::capacity)
                .summaryStatistics();
        LOGGER.info("Calculated table capacity statistics for {} item(s)", result.getCount());
        return result;
    }

    private static String requireText(String text, String name) {
        Objects.requireNonNull(text, name + " must not be null");
        if (text.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank.");
        }
        return text.trim();
    }

    private static void requireLimit(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("Limit must be positive.");
        }
    }

    private static void logSearch(String criteria, int count) {
        if (count == 0) {
            LOGGER.warn("Search by {} in RestaurantTableRepository returned no results", criteria);
        } else {
            LOGGER.info("Search by {} in RestaurantTableRepository returned {} result(s)",
                    criteria, count);
        }
    }

    private static void logOptionalSearch(String criteria, boolean empty) {
        if (empty) {
            LOGGER.warn("Search for {} in RestaurantTableRepository returned no result", criteria);
        } else {
            LOGGER.info("Search for {} in RestaurantTableRepository returned one result", criteria);
        }
    }
}
