package ua.restaurant.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ua.restaurant.model.Customer;
import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;
import java.time.LocalDate;
import java.time.LocalTime;
import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {
    private static Validator validator;
    private static ValidatorFactory factory;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void tableNumberMustMeetMinimumConstraint() {
        assertHasField(new RestaurantTable(0, 4, TableZone.VIP), "tableNumber");
    }

    @Test
    void tableCapacityMustBePositive() {
        assertHasField(new RestaurantTable(1, 0, TableZone.VIP), "capacity");
    }

    @Test
    void tableCapacityMustMeetMaximumConstraint() {
        assertHasField(new RestaurantTable(1, 21, TableZone.VIP), "capacity");
    }

    @Test
    void tableZoneMustNotBeNull() {
        assertHasField(new RestaurantTable(1, 4, null), "zone");
    }

    @Test
    void orderIdMustNotBeBlank() {
        assertHasField(order(""), "orderId");
    }

    @Test
    void orderIdMustMeetSizeConstraint() {
        assertHasField(order("ABC"), "orderId");
    }

    @Test
    void orderIdMustMatchPattern() {
        assertHasField(order("ord-200"), "orderId");
    }

    @Test
    void orderAmountMustBePositive() {
        assertHasField(order("ORD-200", 0.0, 0.0, validReservation()), "totalAmount");
    }

    @Test
    void nestedCustomerEmailMustBeValid() {
        Customer invalidCustomer = new Customer("+380501234567", "Test Guest", "not-an-email");
        Reservation reservation = reservation(invalidCustomer, LocalTime.of(18, 0), LocalTime.of(19, 0));
        assertTrue(validator.validate(order("ORD-201", 100.0, 0.0, reservation))
                .stream().anyMatch(v -> v.getPropertyPath().toString().equals("reservation.customer.email")));
    }

    @Test
    void guestCountMustBePositive() {
        Reservation invalidReservation = new Reservation(
                validCustomer(), validTable(), LocalDate.of(2026, 11, 20),
                LocalTime.of(18, 0), LocalTime.of(19, 0), 0, ReservationStatus.CONFIRMED);
        assertTrue(validator.validate(order("ORD-202", 100.0, 0.0, invalidReservation))
                .stream().anyMatch(v -> v.getPropertyPath().toString().equals("reservation.guestCount")));
    }

    @Test
    void customReservationTimeConstraintAcceptsValidRange() {
        assertTrue(validator.validate(order("ORD-203", 100.0, 0.0, validReservation())).isEmpty());
    }

    @Test
    void customReservationTimeConstraintRejectsInvalidRange() {
        Reservation invalidReservation = reservation(
                validCustomer(), LocalTime.of(20, 0), LocalTime.of(19, 0));
        assertTrue(validator.validate(order("ORD-204", 100.0, 0.0, invalidReservation))
                .stream().anyMatch(v -> v.getPropertyPath().toString().equals("reservation.endTime")));
    }

    @Test
    void discountMustNotBeNegative() {
        assertHasField(order("ORD-205", 100.0, -1.0, validReservation()), "discountAmount");
    }

    @Test
    void reservationGuestCountCannotExceedTableCapacity() {
        Reservation invalidReservation = new Reservation(
                validCustomer(), validTable(), LocalDate.of(2026, 11, 20),
                LocalTime.of(18, 0), LocalTime.of(19, 0), 5, ReservationStatus.CONFIRMED);
        assertTrue(validator.validate(order("ORD-206", 100.0, 0.0, invalidReservation))
                .stream().anyMatch(v -> v.getPropertyPath().toString().equals("reservation.guestCount")));
    }

    @Test
    void discountCannotExceedOrderTotal() {
        assertTrue(validator.validate(order("ORD-207", 100.0, 150.0, validReservation()))
                .stream().anyMatch(v -> v.getPropertyPath().toString().equals("discountAmount")));
    }

    private static void assertHasField(Object value, String field) {
        assertTrue(validator.validate(value).stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals(field)));
    }

    private static RestaurantOrder order(String id) {
        return order(id, 100.0, 10.0, validReservation());
    }

    private static RestaurantOrder order(String id, double total, double discount, Reservation reservation) {
        return new RestaurantOrder(id, reservation, total, discount);
    }

    private static Reservation validReservation() {
        return reservation(validCustomer(), LocalTime.of(18, 0), LocalTime.of(19, 0));
    }

    private static Reservation reservation(Customer customer, LocalTime start, LocalTime end) {
        return new Reservation(customer, validTable(), LocalDate.of(2026, 11, 20),
                start, end, 2, ReservationStatus.CONFIRMED);
    }

    private static Customer validCustomer() {
        return new Customer("+380501234567", "Test Guest", "test@example.com");
    }

    private static RestaurantTable validTable() {
        return new RestaurantTable(12, 4, TableZone.VIP);
    }
}
