package ua.restaurant.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.restaurant.model.Customer;
import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the Lab 5 ordering, searching, grouping, and stream behavior.
 */
@DisplayName("Lab 5 repository features")
class Lab5RepositoryTest {

    @Test
    @DisplayName("Natural table order sorts a list with Collections.sort")
    void naturalTableOrderUsesCollectionsSort() {
        List<RestaurantTable> tables = new ArrayList<>(List.of(
                table(3, 4, TableZone.VIP),
                table(1, 2, TableZone.TERRACE),
                table(2, 4, TableZone.MAIN_HALL)));

        Collections.sort(tables);

        assertEquals(List.of(
                table(1, 2, TableZone.TERRACE),
                table(2, 4, TableZone.MAIN_HALL),
                table(3, 4, TableZone.VIP)), tables);
    }

    @Test
    @DisplayName("Natural order of restaurant orders follows order ID")
    void naturalOrderOfOrdersUsesOrderId() {
        List<RestaurantOrder> orders = new ArrayList<>(List.of(
                order("ORD-3", 30.0, 0.0, LocalDate.of(2026, 12, 5)),
                order("ORD-1", 10.0, 0.0, LocalDate.of(2026, 12, 5)),
                order("ORD-2", 20.0, 0.0, LocalDate.of(2026, 12, 5))));

        Collections.sort(orders);

        assertEquals(List.of("ORD-1", "ORD-2", "ORD-3"),
                orders.stream().map(RestaurantOrder::getOrderId).toList());
    }

    @Test
    @DisplayName("Multi-level comparator sorts equal capacities by descending zone")
    void multiLevelComparatorUsesSecondaryKey() {
        RestaurantTableRepository repository = new RestaurantTableRepository();
        repository.addAll(List.of(
                table(1, 4, TableZone.MAIN_HALL),
                table(2, 4, TableZone.VIP),
                table(3, 2, TableZone.BAR)));

        List<RestaurantTable> sorted = repository.sortByCapacityDescendingThenZone();

        assertEquals(2, sorted.get(0).tableNumber());
        assertEquals(1, sorted.get(1).tableNumber());
        assertEquals(3, sorted.get(2).tableNumber());
    }

    @Test
    @DisplayName("Identity sorting in ASC and DESC returns reversed lists")
    void identitySortingSupportsBothDirections() {
        RestaurantTableRepository repository = new RestaurantTableRepository();
        repository.addAll(List.of(
                table(10, 4, TableZone.VIP),
                table(2, 4, TableZone.BAR),
                table(1, 2, TableZone.TERRACE)));

        List<RestaurantTable> ascending = repository.findAllSortedByIdentity(SortOrder.ASC);
        List<RestaurantTable> descending = repository.findAllSortedByIdentity(SortOrder.DESC);

        assertEquals(List.of("1", "10", "2"),
                ascending.stream().map(RestaurantTable::identity).toList());
        assertEquals(ascending.reversed(), descending);
    }

    @Test
    @DisplayName("Fractional order amounts are compared without truncation")
    void fractionalAmountsAreSortedCorrectly() {
        RestaurantOrderRepository repository = new RestaurantOrderRepository();
        repository.addAll(List.of(
                order("ORD-2", 10.55, 0.0, LocalDate.of(2026, 12, 5)),
                order("ORD-1", 10.10, 0.0, LocalDate.of(2026, 12, 5))));

        assertEquals(List.of("ORD-1", "ORD-2"),
                repository.sortByTotalAmountAscending().stream()
                        .map(RestaurantOrder::getOrderId).toList());
    }

    @Test
    @DisplayName("TreeSet comparator equality can exclude unequal table objects")
    void treeSetUsesComparatorEqualityInsteadOfEquals() {
        RestaurantTable first = table(1, 4, TableZone.MAIN_HALL);
        RestaurantTable second = table(2, 4, TableZone.VIP);
        TreeSet<RestaurantTable> tablesByCapacity =
                new TreeSet<>(Comparator.comparingInt(RestaurantTable::capacity));

        tablesByCapacity.add(first);
        tablesByCapacity.add(second);

        assertNotEquals(first, second);
        assertEquals(1, tablesByCapacity.size());
    }

    @Test
    @DisplayName("Table text search finds zone names and applies a limit")
    void tableTextSearchFindsZone() {
        RestaurantTableRepository repository = new RestaurantTableRepository();
        repository.addAll(List.of(
                table(1, 4, TableZone.VIP),
                table(2, 6, TableZone.VIP),
                table(3, 2, TableZone.TERRACE)));

        assertEquals(List.of(1),
                repository.findByZoneName("VIP", 1).stream()
                        .map(RestaurantTable::tableNumber).toList());
    }

    @Test
    @DisplayName("Table capacity range includes its bounds and excludes outside values")
    void tableCapacityRangeIsInclusive() {
        RestaurantTableRepository repository = new RestaurantTableRepository();
        repository.addAll(List.of(
                table(1, 2, TableZone.TERRACE),
                table(2, 4, TableZone.MAIN_HALL),
                table(3, 8, TableZone.VIP)));

        assertEquals(List.of(2, 4),
                repository.findByCapacityRange(2, 4, 10).stream()
                        .map(RestaurantTable::capacity).toList());
    }

    @Test
    @DisplayName("Table search with two conditions requires both conditions")
    void tableSearchRequiresBothConditions() {
        RestaurantTableRepository repository = new RestaurantTableRepository();
        repository.addAll(List.of(
                table(1, 2, TableZone.MAIN_HALL),
                table(2, 6, TableZone.VIP),
                table(3, 4, TableZone.MAIN_HALL)));

        assertEquals(List.of(3),
                repository.findByZoneAndMinimumCapacity(TableZone.MAIN_HALL, 4, 10).stream()
                        .map(RestaurantTable::tableNumber).toList());
    }

    @Test
    @DisplayName("Table projection maps tables to distinct sorted numbers")
    void tableNumberProjectionUsesMapAndDistinct() {
        RestaurantTableRepository repository = new RestaurantTableRepository();
        repository.addAll(List.of(
                table(3, 4, TableZone.VIP),
                table(1, 6, TableZone.VIP),
                table(2, 2, TableZone.TERRACE)));

        assertEquals(List.of(1, 3),
                repository.findTableNumbersByZone(TableZone.VIP, 10));
    }

    @Test
    @DisplayName("Missing table search returns Optional.empty")
    void missingTableReturnsEmptyOptional() {
        RestaurantTableRepository repository = new RestaurantTableRepository();

        assertTrue(repository.findFirstByTableNumber(999).isEmpty());
    }

    @Test
    @DisplayName("Order text search finds a partial order ID")
    void orderTextSearchFindsPartialId() {
        RestaurantOrderRepository repository = new RestaurantOrderRepository();
        repository.addAll(List.of(
                order("ORD-100", 10.0, 0.0, LocalDate.of(2026, 12, 5)),
                order("INV-200", 20.0, 0.0, LocalDate.of(2026, 12, 5))));

        assertEquals(List.of("ORD-100"),
                repository.findByOrderIdPart("ord-", 10).stream()
                        .map(RestaurantOrder::getOrderId).toList());
    }

    @Test
    @DisplayName("Order amount range includes exact bounds and excludes outside values")
    void orderAmountRangeUsesInclusiveBounds() {
        RestaurantOrderRepository repository = new RestaurantOrderRepository();
        repository.addAll(List.of(
                order("ORD-1", 9.99, 0.0, LocalDate.of(2026, 12, 5)),
                order("ORD-2", 10.10, 0.0, LocalDate.of(2026, 12, 5)),
                order("ORD-3", 10.55, 0.0, LocalDate.of(2026, 12, 5)),
                order("ORD-4", 10.90, 0.0, LocalDate.of(2026, 12, 5))));

        assertEquals(List.of("ORD-2", "ORD-3"),
                repository.findByTotalAmountRange(10.10, 10.55, 10).stream()
                        .map(RestaurantOrder::getOrderId).toList());
    }

    @Test
    @DisplayName("Order search with two conditions excludes items satisfying only one")
    void orderSearchRequiresBothConditions() {
        RestaurantOrderRepository repository = new RestaurantOrderRepository();
        repository.addAll(List.of(
                order("ORD-1", 100.10, 10.0, LocalDate.of(2026, 12, 5)),
                order("ORD-2", 90.00, 5.0, LocalDate.of(2026, 12, 5)),
                order("ORD-3", 120.00, 20.0, LocalDate.of(2026, 12, 5))));

        assertEquals(List.of("ORD-1"),
                repository.findByAmountAndDiscountConditions(100.0, 15.0, 10).stream()
                        .map(RestaurantOrder::getOrderId).toList());
    }

    @Test
    @DisplayName("Single order search returns Optional.empty when no item matches")
    void missingOrderReturnsEmptyOptional() {
        RestaurantOrderRepository repository = new RestaurantOrderRepository();

        assertTrue(repository.findFirstByOrderIdPart("missing").isEmpty());
    }

    @Test
    @DisplayName("Distinct reservation date search removes duplicate dates")
    void distinctReservationDatesAreUniqueAndSorted() {
        RestaurantOrderRepository repository = new RestaurantOrderRepository();
        repository.addAll(List.of(
                order("ORD-1", 100.0, 0.0, LocalDate.of(2026, 12, 6)),
                order("ORD-2", 200.0, 0.0, LocalDate.of(2026, 12, 5)),
                order("ORD-3", 300.0, 0.0, LocalDate.of(2026, 12, 6))));

        assertEquals(List.of(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 6)),
                repository.findDistinctReservationDatesInAmountRange(50.0, 350.0, 10));
    }

    @Test
    @DisplayName("Grouping tables by zone returns expected groups and group sizes")
    void groupingTablesByZoneReturnsExpectedGroups() {
        RestaurantTableRepository repository = new RestaurantTableRepository();
        repository.addAll(List.of(
                table(1, 4, TableZone.MAIN_HALL),
                table(2, 6, TableZone.MAIN_HALL),
                table(3, 2, TableZone.VIP)));

        assertEquals(2, repository.groupByZone().size());
        assertEquals(2, repository.groupByZone().get(TableZone.MAIN_HALL).size());
        assertEquals(1L, repository.countByZone().get(TableZone.VIP));
    }

    @Test
    @DisplayName("Empty order aggregation returns zero-valued statistics")
    void emptyAggregationReturnsZeroStatistics() {
        RestaurantOrderRepository repository = new RestaurantOrderRepository();

        assertEquals(0.0, repository.totalAmountSum());
        assertEquals(0L, repository.totalAmountStatistics().getCount());
        assertEquals(0.0, repository.totalAmountStatistics().getSum());
    }

    @Test
    @DisplayName("A consumed stream cannot be reused")
    void consumedStreamCannotBeReused() {
        RestaurantTableRepository repository = new RestaurantTableRepository();
        repository.add(table(1, 4, TableZone.MAIN_HALL));
        var stream = repository.stream();

        assertEquals(1L, stream.count());
        assertThrows(IllegalStateException.class, stream::count);
    }

    @Test
    @DisplayName("Natural table comparison is consistent with equals")
    void tableNaturalOrderIsConsistentWithEquals() {
        RestaurantTable first = table(1, 4, TableZone.MAIN_HALL);
        RestaurantTable equal = table(1, 4, TableZone.MAIN_HALL);
        RestaurantTable different = table(1, 5, TableZone.MAIN_HALL);

        assertEquals(0, first.compareTo(equal));
        assertEquals(first, equal);
        assertNotEquals(0, first.compareTo(different));
        assertNotEquals(first, different);
    }

    @Test
    @DisplayName("Natural order comparison of orders is consistent with equals")
    void orderNaturalOrderIsConsistentWithEquals() {
        RestaurantOrder first = order("ORD-1", 100.0, 0.0, LocalDate.of(2026, 12, 5));
        RestaurantOrder equal = order("ORD-1", 200.0, 0.0, LocalDate.of(2026, 12, 6));
        RestaurantOrder different = order("ORD-2", 100.0, 0.0, LocalDate.of(2026, 12, 5));

        assertEquals(0, first.compareTo(equal));
        assertEquals(first, equal);
        assertNotEquals(0, first.compareTo(different));
        assertNotEquals(first, different);
    }

    private static RestaurantTable table(int number, int capacity, TableZone zone) {
        return new RestaurantTable(number, capacity, zone);
    }

    private static RestaurantOrder order(
            String orderId, double amount, double discount, LocalDate date) {
        Customer customer = new Customer(
                "+380501234567", "Test Customer", "test@example.com");
        RestaurantTable table = new RestaurantTable(1, 4, TableZone.MAIN_HALL);
        Reservation reservation = new Reservation(
                customer, table, date, LocalTime.of(18, 0), LocalTime.of(19, 0),
                2, ReservationStatus.PENDING);
        return new RestaurantOrder(orderId, reservation, amount, discount);
    }
}
