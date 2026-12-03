package ua.restaurant.util;

import org.junit.jupiter.api.Test;
import ua.restaurant.model.Customer;
import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RestaurantUtilsTest {

    @Test
    void createsCustomerRecordWithNormalizedFields() {
        Customer customer = new Customer("+380 (50) 123-45-67", "  maria tkachenko ",
                "MARIA@EXAMPLE.COM");

        assertEquals("+380501234567", customer.phone());
        assertEquals("Maria Tkachenko", customer.name());
        assertEquals("maria@example.com", customer.email());
    }

    @Test
    void createsRestaurantTableRecordWithValidValues() {
        RestaurantTable table = new RestaurantTable(15, 8, TableZone.TERRACE);

        assertEquals(15, table.tableNumber());
        assertEquals(8, table.capacity());
        assertEquals(TableZone.TERRACE, table.zone());
    }

    @Test
    void rejectsRestaurantTableOutsideDomainLimits() {
        assertThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(201, 4, TableZone.VIP));
    }

    @Test
    void calculatesReservationDurationInMinutes() {
        Reservation reservation = createReservation();

        assertEquals(90L, RestaurantUtils.durationMinutes(reservation));
    }

    @Test
    void calculatesFinalOrderAmountAfterDiscount() {
        RestaurantOrder order = new RestaurantOrder("ORD-TEST", createReservation(),
                1250.0, 175.0);

        assertEquals(1075.0, RestaurantUtils.finalAmount(order), 0.000001);
    }

    @Test
    void updatesDiscountAndRecalculatesFinalAmount() {
        RestaurantOrder order = new RestaurantOrder("ORD-UPDATE", createReservation(),
                1250.0, 150.0);
        order.setDiscountAmount(200.0);

        assertEquals(1050.0, RestaurantUtils.finalAmount(order), 0.000001);
    }

    @Test
    void rejectsDiscountGreaterThanTotalAmount() {
        RestaurantOrder order = new RestaurantOrder("ORD-INVALID", createReservation(),
                800.0, 100.0);

        assertThrows(IllegalArgumentException.class, () -> order.setDiscountAmount(900.0));
    }

    private static Reservation createReservation() {
        Customer customer = new Customer("+380501234567", "Test Guest", "test@example.com");
        RestaurantTable table = new RestaurantTable(1, 4, TableZone.MAIN_HALL);
        return new Reservation(customer, table,
                LocalDate.of(2026, 12, 5),
                LocalTime.of(18, 0), LocalTime.of(19, 30),
                2, ReservationStatus.CONFIRMED);
    }
}
