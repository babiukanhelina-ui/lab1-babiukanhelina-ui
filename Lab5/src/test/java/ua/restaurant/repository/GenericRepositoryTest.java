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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("GenericRepository")
class GenericRepositoryTest {

    @Test
    @DisplayName("Adds an item and finds it by identity")
    void addAndFindByIdentity() {
        GenericRepository<Customer> repository =
                new GenericRepository<>(Customer.class, Customer::phone);
        Customer customer = customer("+380501234567");

        repository.add(customer);

        assertSame(customer, repository.findByIdentity(customer.phone()).orElseThrow());
        assertEquals(1, repository.size());
    }

    @Test
    @DisplayName("Returns Optional.empty when an identity is absent")
    void findByIdentityReturnsEmptyForMissingItem() {
        GenericRepository<Customer> repository =
                new GenericRepository<>(Customer.class, Customer::phone);

        Optional<Customer> result = repository.findByIdentity("+380000000000");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Rejects duplicate identities and names the identity and type")
    void addRejectsDuplicateIdentity() {
        GenericRepository<Customer> repository =
                new GenericRepository<>(Customer.class, Customer::phone);
        repository.add(customer("+380501234567"));

        DuplicateIdentityException exception = assertThrows(
                DuplicateIdentityException.class,
                () -> repository.add(new Customer(
                        "+380501234567", "Another Person", "another@example.com")));

        assertTrue(exception.getMessage().contains("+380501234567"));
        assertTrue(exception.getMessage().contains("Customer"));
    }

    @Test
    @DisplayName("Returns false instead of throwing when addIfAbsent sees a duplicate")
    void addIfAbsentReturnsFalseForDuplicate() {
        GenericRepository<Customer> repository =
                new GenericRepository<>(Customer.class, Customer::phone);
        repository.add(customer("+380501234567"));

        boolean added = repository.addIfAbsent(new Customer(
                "+380501234567", "Another Person", "another@example.com"));

        assertFalse(added);
        assertEquals(1, repository.size());
    }

    @Test
    @DisplayName("Rejects null items")
    void addRejectsNullItem() {
        GenericRepository<Customer> repository =
                new GenericRepository<>(Customer.class, Customer::phone);

        assertThrows(IllegalArgumentException.class, () -> repository.add(null));
    }

    @Test
    @DisplayName("Rejects null or blank identities returned by the extractor")
    void addRejectsBlankExtractedIdentity() {
        GenericRepository<String> repository =
                new GenericRepository<>(String.class, value -> value);

        assertThrows(IllegalArgumentException.class, () -> repository.add("   "));
    }

    @Test
    @DisplayName("Adds a batch atomically when all identities are unique")
    void addAllStoresAllUniqueItems() {
        GenericRepository<String> repository =
                new GenericRepository<>(String.class, value -> value);

        repository.addAll(List.of("A", "B", "C"));

        assertEquals(List.of("A", "B", "C"), repository.findAll());
        assertEquals(3, repository.size());
    }

    @Test
    @DisplayName("Accepts collections of subtype elements")
    void addAllAcceptsSubtypeCollection() {
        GenericRepository<CharSequence> repository =
                new GenericRepository<>(CharSequence.class, CharSequence::toString);
        List<String> strings = List.of("A", "B");

        repository.addAll(strings);

        assertEquals(List.of("A", "B"), repository.findAll());
    }

    @Test
    @DisplayName("Does not partially add a batch containing a duplicate")
    void addAllIsAtomicWhenDuplicateOccurs() {
        GenericRepository<String> repository =
                new GenericRepository<>(String.class, value -> value);
        repository.add("A");

        assertThrows(DuplicateIdentityException.class,
                () -> repository.addAll(List.of("B", "A", "C")));

        assertEquals(List.of("A"), repository.findAll());
        assertEquals(1, repository.size());
    }

    @Test
    @DisplayName("Returns a defensive copy from findAll")
    void findAllReturnsDefensiveCopy() {
        GenericRepository<String> repository =
                new GenericRepository<>(String.class, value -> value);
        repository.addAll(List.of("A", "B"));

        List<String> firstCopy = repository.findAll();
        firstCopy.remove("A");
        firstCopy.add("C");

        List<String> secondCopy = repository.findAll();
        assertEquals(List.of("A", "B"), secondCopy);
        assertNotSame(firstCopy, secondCopy);
    }

    @Test
    @DisplayName("Removes an existing identity and returns false for a missing one")
    void removeByIdentityHandlesExistingAndMissingItems() {
        GenericRepository<String> repository =
                new GenericRepository<>(String.class, value -> value);
        repository.add("A");

        assertTrue(repository.removeByIdentity("A"));
        assertFalse(repository.removeByIdentity("A"));
        assertEquals(0, repository.size());
    }

    @Test
    @DisplayName("Supports independent repositories for records and mutable domain objects")
    void supportsDifferentDomainTypesAndStableMutableIdentities() {
        GenericRepository<Customer> customers =
                new GenericRepository<>(Customer.class, Customer::phone);
        GenericRepository<RestaurantTable> tables =
                new GenericRepository<>(RestaurantTable.class,
                        table -> Integer.toString(table.tableNumber()));
        GenericRepository<Reservation> reservations =
                new GenericRepository<>(Reservation.class, GenericRepositoryTest::reservationIdentity);
        GenericRepository<RestaurantOrder> orders =
                new GenericRepository<>(RestaurantOrder.class, RestaurantOrder::getOrderId);

        Customer customer = customer("+380501234567");
        RestaurantTable table = new RestaurantTable(12, 4, TableZone.MAIN_HALL);
        Reservation reservation = reservation(customer, table);
        RestaurantOrder order = new RestaurantOrder("ORDER-12", reservation, 900.0, 50.0);

        customers.add(customer);
        tables.add(table);
        reservations.add(reservation);
        orders.add(order);

        reservation.setStatus(ReservationStatus.CONFIRMED);
        order.setDiscountAmount(100.0);

        assertSame(customer, customers.findByIdentity(customer.phone()).orElseThrow());
        assertSame(table, tables.findByIdentity("12").orElseThrow());
        assertSame(reservation,
                reservations.findByIdentity(reservationIdentity(reservation)).orElseThrow());
        assertSame(order, orders.findByIdentity("ORDER-12").orElseThrow());
    }

    @Test
    @DisplayName("Rejects null and blank lookup identities")
    void lookupRejectsInvalidIdentity() {
        GenericRepository<String> repository =
                new GenericRepository<>(String.class, value -> value);

        assertThrows(IllegalArgumentException.class, () -> repository.findByIdentity(null));
        assertThrows(IllegalArgumentException.class, () -> repository.removeByIdentity(" "));
    }

    @Test
    @DisplayName("Rejects a null batch")
    void addAllRejectsNullCollection() {
        GenericRepository<String> repository =
                new GenericRepository<>(String.class, value -> value);

        assertThrows(IllegalArgumentException.class, () -> repository.addAll(null));
        assertEquals(0, repository.size());
    }

    private static Customer customer(String phone) {
        return new Customer(phone, "Test Customer", "test@example.com");
    }

    private static Reservation reservation(Customer customer, RestaurantTable table) {
        return new Reservation(customer, table, LocalDate.of(2026, 12, 5),
                LocalTime.of(18, 0), LocalTime.of(19, 0), 2, ReservationStatus.PENDING);
    }

    private static String reservationIdentity(Reservation reservation) {
        return reservation.getTable().tableNumber()
                + "|" + reservation.getReservationDate()
                + "|" + reservation.getStartTime()
                + "|" + reservation.getEndTime();
    }
}
