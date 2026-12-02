package ua.restaurant;

import ua.restaurant.model.Customer;
import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;
import ua.restaurant.util.RestaurantUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

/** Dependency-free regression checks executed by the Gradle verifyDomain task. */
public final class DomainVerification {

    private static int checks;

    private DomainVerification() {
        // No instances.
    }

    public static void main(String[] args) {
        verifyRecordModels();
        verifyEnums();
        verifyValidation();
        verifyReservationIdentityAndState();
        verifyOrderAndCalculations();
        verifyFormattingAndPackageVisibilityFacade();
        System.out.println("Verification checks passed: " + checks);
    }

    private static void verifyRecordModels() {
        Customer customer = new Customer(
                "+380 (50) 123-45-67", "  aNHelina   bABIUK ", "  A@EXAMPLE.COM  ");
        check(customer.phone().equals("+380501234567"), "Phone normalization");
        check(customer.name().equals("Anhelina Babiuk"), "Name normalization");
        check(customer.email().equals("a@example.com"), "Email normalization");

        Customer same = new Customer(
                "+380501234567", "Anhelina Babiuk", "a@example.com");
        check(customer.equals(same), "Record equals");
        check(customer.hashCode() == same.hashCode(), "Record hashCode");
        check(customer.toString().contains("Anhelina Babiuk"), "Record toString");
        check(Customer.class.isRecord(), "Customer is a record");

        RestaurantTable table = new RestaurantTable(200, 20, TableZone.VIP);
        check(table.tableNumber() == 200, "Maximum table number");
        check(table.capacity() == 20, "Maximum table capacity");
        check(table.zone() == TableZone.VIP, "Record with enum component");
        check(RestaurantTable.class.isRecord(), "RestaurantTable is a record");
    }

    private static void verifyEnums() {
        check(TableZone.values().length == 4, "Number of restaurant zones");
        check(ReservationStatus.values().length == 5, "Number of reservation statuses");
        check(TableZone.valueOf("VIP") == TableZone.VIP, "Enum valueOf");
        check(TableZone.VIP == TableZone.valueOf("VIP"), "Enum comparison with ==");
        check(ReservationStatus.COMPLETED.isTerminal(), "COMPLETED is terminal");
        check(ReservationStatus.CANCELLED.isTerminal(), "CANCELLED is terminal");
        check(!ReservationStatus.PENDING.isTerminal(), "PENDING is not terminal");

        check(!RestaurantUtils.zoneDescription(TableZone.MAIN_HALL).isBlank(),
                "Switch expression for MAIN_HALL");
        check(!RestaurantUtils.zoneDescription(TableZone.TERRACE).isBlank(),
                "Switch expression for TERRACE");
        check(RestaurantUtils.zoneDescription(TableZone.VIP).contains("VIP"),
                "Switch expression for VIP");
        check(!RestaurantUtils.zoneDescription(TableZone.BAR).isBlank(),
                "Switch expression for BAR");
        check(!RestaurantUtils.availableAction(ReservationStatus.PENDING).isBlank(),
                "Switch expression for PENDING");
        check(!RestaurantUtils.availableAction(ReservationStatus.CONFIRMED).isBlank(),
                "Switch expression for CONFIRMED");
        check(!RestaurantUtils.availableAction(ReservationStatus.SEATED).isBlank(),
                "Switch expression for SEATED");
        check(RestaurantUtils.availableAction(ReservationStatus.COMPLETED)
                .equals(RestaurantUtils.availableAction(ReservationStatus.CANCELLED)),
                "Grouping terminal statuses in switch");
        expectThrows(IllegalArgumentException.class, () -> TableZone.valueOf("GARDEN"),
                "Invalid enum valueOf");
    }

    private static void verifyValidation() {
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(0, 4, TableZone.VIP), "Table number below minimum");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(201, 4, TableZone.VIP), "Table number above maximum");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(1, 0, TableZone.VIP), "Table capacity below minimum");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(1, 21, TableZone.VIP), "Table capacity above maximum");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(1, 4, null), "Null table zone");
        expectThrows(IllegalArgumentException.class,
                () -> new Customer("   ", "Name", "a@b"), "Blank phone");
        expectThrows(IllegalArgumentException.class,
                () -> new Customer("123", "   ", "a@b"), "Blank name");
        expectThrows(IllegalArgumentException.class,
                () -> new Customer("123", "Name", "   "), "Blank email");
        expectThrows(IllegalArgumentException.class,
                () -> new Customer("123", "Name", "invalid-email"), "Email without @");
        check(new Customer("not-a-formatted-phone", "Name", "x@y")
                .phone().equals("notaformattedphone"),
                "Phone has no additional format requirement in the domain profile");
    }

    private static void verifyReservationIdentityAndState() {
        Customer firstCustomer = new Customer("123", "First Guest", "first@example.com");
        Customer secondCustomer = new Customer("456", "Second Guest", "second@example.com");
        RestaurantTable table = new RestaurantTable(12, 6, TableZone.MAIN_HALL);
        LocalDate date = LocalDate.of(2026, 12, 5);
        LocalTime start = LocalTime.of(18, 30);
        LocalTime end = LocalTime.of(20, 0);

        Reservation first = new Reservation(firstCustomer, table, date, start, end,
                4, ReservationStatus.PENDING);
        Reservation sameSlot = new Reservation(secondCustomer, table, date, start, end,
                2, ReservationStatus.CONFIRMED);
        Reservation anotherSlot = new Reservation(secondCustomer, table, date,
                LocalTime.of(20, 0), LocalTime.of(21, 0),
                2, ReservationStatus.PENDING);

        check(first.equals(sameSlot), "Reservation identity uses table and time slot");
        check(first.hashCode() == sameSlot.hashCode(), "Hash code for the same reservation slot");
        check(!first.equals(anotherSlot), "Different reservation time slots are not equal");

        Set<Reservation> slots = new HashSet<>();
        slots.add(first);
        slots.add(sameSlot);
        slots.add(anotherSlot);
        check(slots.size() == 2, "HashSet uses reservation identity");

        first.setStatus(ReservationStatus.SEATED);
        check(first.getStatus() == ReservationStatus.SEATED, "Mutable reservation status update");
        check(first.getGuestCount() == 4, "Get guest count");
        check(first.getCustomer().equals(firstCustomer), "Get customer");
        check(first.getTable().equals(table), "Get restaurant table");
        check(first.getReservationDate().equals(date), "Get reservation date");

        expectThrows(IllegalArgumentException.class,
                () -> first.setStatus(null), "Null status in setter");
        expectThrows(IllegalArgumentException.class,
                () -> new Reservation(firstCustomer, table, date, start, end,
                        0, ReservationStatus.PENDING), "Zero guests");
        expectThrows(IllegalArgumentException.class,
                () -> new Reservation(firstCustomer, table, date, start, end,
                        7, ReservationStatus.PENDING), "Guest count exceeds table capacity");
        expectThrows(IllegalArgumentException.class,
                () -> new Reservation(firstCustomer, table, date, end, start,
                        2, ReservationStatus.PENDING), "End time precedes start time");
    }

    private static void verifyOrderAndCalculations() {
        Customer customer = new Customer("123", "Test Guest", "test@example.com");
        RestaurantTable table = new RestaurantTable(1, 4, TableZone.BAR);
        Reservation reservation = new Reservation(customer, table,
                LocalDate.of(2026, 12, 5), LocalTime.of(12, 0), LocalTime.of(13, 30),
                3, ReservationStatus.CONFIRMED);

        RestaurantOrder order = new RestaurantOrder("ORD-1", reservation, 1250.0, 150.0);
        check(order.getOrderId().equals("ORD-1"), "Order ID");
        check(order.getReservation() == reservation, "Reservation reference");
        check(order.getTotalAmount() == 1250.0, "Total amount");
        check(order.getDiscountAmount() == 150.0, "Initial discount");
        check(RestaurantUtils.finalAmount(order) == 1100.0, "Amount after initial discount");

        order.setDiscountAmount(175.0);
        check(order.getDiscountAmount() == 175.0, "Discount update");
        check(RestaurantUtils.finalAmount(order) == 1075.0, "Amount after updated discount");
        check(RestaurantUtils.durationMinutes(reservation) == 90L, "Reservation duration");

        RestaurantOrder sameId = new RestaurantOrder("ORD-1", reservation, 500.0, 0.0);
        check(order.equals(sameId), "Order identity uses orderId");
        check(order.hashCode() == sameId.hashCode(), "Order hash code");

        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantOrder("   ", reservation, 100.0, 0.0),
                "Blank order ID");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantOrder("ORD-2", reservation, -1.0, 0.0),
                "Negative total amount");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantOrder("ORD-2", reservation, 100.0, 101.0),
                "Discount exceeds total amount");
        expectThrows(IllegalArgumentException.class,
                () -> order.setDiscountAmount(-0.01), "Negative discount");
        expectThrows(IllegalArgumentException.class,
                () -> order.setDiscountAmount(Double.NaN), "NaN discount");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantOrder("ORD-3", reservation,
                        Double.POSITIVE_INFINITY, 0.0), "Infinite total amount");
    }

    private static void verifyFormattingAndPackageVisibilityFacade() {
        check(RestaurantUtils.normalize("  one   two  ", "text").equals("one two"),
                "Whitespace normalization");
        check(RestaurantUtils.normalizeUpper("  test ", "text").equals("TEST"),
                "Uppercase normalization");
        check(RestaurantUtils.formatMoney(12.5).equals("12.50"), "Money formatting");
        expectThrows(IllegalArgumentException.class,
                () -> RestaurantUtils.formatMoney(Double.NaN), "Formatting NaN");
        expectThrows(IllegalArgumentException.class,
                () -> RestaurantUtils.durationMinutes(null), "Null reservation for duration");
        expectThrows(IllegalArgumentException.class,
                () -> RestaurantUtils.finalAmount(null), "Null order for finalAmount");
        check(RestaurantUtils.packagePrivateAccessDemonstration().contains("ValidationHelper"),
                "Package-private helpers demonstration through facade");
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError("Verification failed: " + description);
        }
        checks++;
    }

    private static void expectThrows(Class<? extends Throwable> expected,
                                     Runnable action,
                                     String description) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) {
                checks++;
                return;
            }
            throw new AssertionError("Wrong exception for " + description + ": " + actual, actual);
        }
        throw new AssertionError("Expected " + expected.getSimpleName() + " for " + description);
    }
}
