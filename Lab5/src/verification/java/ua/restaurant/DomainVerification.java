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
        check(customer.phone().equals("+380501234567"), "Нормалізація телефона");
        check(customer.name().equals("Anhelina Babiuk"), "Нормалізація імені");
        check(customer.email().equals("a@example.com"), "Нормалізація email");

        Customer same = new Customer(
                "+380501234567", "Anhelina Babiuk", "a@example.com");
        check(customer.equals(same), "Record equals");
        check(customer.hashCode() == same.hashCode(), "Record hashCode");
        check(customer.toString().contains("Anhelina Babiuk"), "Record toString");
        check(Customer.class.isRecord(), "Customer є record");

        RestaurantTable table = new RestaurantTable(200, 20, TableZone.VIP);
        check(table.tableNumber() == 200, "Верхня межа номера столика");
        check(table.capacity() == 20, "Верхня межа місткості");
        check(table.zone() == TableZone.VIP, "Record з enum-компонентом");
        check(RestaurantTable.class.isRecord(), "RestaurantTable є record");
    }

    private static void verifyEnums() {
        check(TableZone.values().length == 4, "Кількість зон ресторану");
        check(ReservationStatus.values().length == 5, "Кількість статусів бронювання");
        check(TableZone.valueOf("VIP") == TableZone.VIP, "Enum valueOf");
        check(TableZone.VIP == TableZone.valueOf("VIP"), "Порівняння enum через ==");
        check(ReservationStatus.COMPLETED.isTerminal(), "COMPLETED є кінцевим статусом");
        check(ReservationStatus.CANCELLED.isTerminal(), "CANCELLED є кінцевим статусом");
        check(!ReservationStatus.PENDING.isTerminal(), "PENDING не є кінцевим статусом");

        check(RestaurantUtils.zoneDescription(TableZone.MAIN_HALL).contains("зала"),
                "Switch для MAIN_HALL");
        check(RestaurantUtils.zoneDescription(TableZone.TERRACE).contains("тераса"),
                "Switch для TERRACE");
        check(RestaurantUtils.zoneDescription(TableZone.VIP).contains("VIP"),
                "Switch для VIP");
        check(RestaurantUtils.zoneDescription(TableZone.BAR).contains("бару"),
                "Switch для BAR");
        check(!RestaurantUtils.availableAction(ReservationStatus.PENDING).isBlank(),
                "Switch для PENDING");
        check(!RestaurantUtils.availableAction(ReservationStatus.CONFIRMED).isBlank(),
                "Switch для CONFIRMED");
        check(!RestaurantUtils.availableAction(ReservationStatus.SEATED).isBlank(),
                "Switch для SEATED");
        check(RestaurantUtils.availableAction(ReservationStatus.COMPLETED)
                .equals(RestaurantUtils.availableAction(ReservationStatus.CANCELLED)),
                "Групування кінцевих статусів у switch");
        expectThrows(IllegalArgumentException.class, () -> TableZone.valueOf("GARDEN"),
                "Некоректний enum valueOf");
    }

    private static void verifyValidation() {
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(0, 4, TableZone.VIP), "Номер столика нижче межі");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(201, 4, TableZone.VIP), "Номер столика вище межі");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(1, 0, TableZone.VIP), "Місткість нижче межі");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(1, 21, TableZone.VIP), "Місткість вище межі");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantTable(1, 4, null), "Null-зона столика");
        expectThrows(IllegalArgumentException.class,
                () -> new Customer("   ", "Name", "a@b"), "Порожній телефон");
        expectThrows(IllegalArgumentException.class,
                () -> new Customer("123", "   ", "a@b"), "Порожнє ім'я");
        expectThrows(IllegalArgumentException.class,
                () -> new Customer("123", "Name", "   "), "Порожній email");
        expectThrows(IllegalArgumentException.class,
                () -> new Customer("123", "Name", "invalid-email"), "Email без @");
        check(new Customer("not-a-formatted-phone", "Name", "x@y")
                .phone().equals("notaformattedphone"),
                "Телефон не має додаткового формату поза вимогами профілю");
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

        check(first.equals(sameSlot), "Identity бронювання визначається столиком і часовим слотом");
        check(first.hashCode() == sameSlot.hashCode(), "HashCode однакового слота");
        check(!first.equals(anotherSlot), "Різні часові слоти не рівні");

        Set<Reservation> slots = new HashSet<>();
        slots.add(first);
        slots.add(sameSlot);
        slots.add(anotherSlot);
        check(slots.size() == 2, "HashSet враховує identity бронювання");

        first.setStatus(ReservationStatus.SEATED);
        check(first.getStatus() == ReservationStatus.SEATED, "Зміна mutable status");
        check(first.getGuestCount() == 4, "Отримання кількості гостей");
        check(first.getCustomer().equals(firstCustomer), "Отримання клієнта");
        check(first.getTable().equals(table), "Отримання столика");
        check(first.getReservationDate().equals(date), "Отримання дати");

        expectThrows(IllegalArgumentException.class,
                () -> first.setStatus(null), "Null-статус у setter");
        expectThrows(IllegalArgumentException.class,
                () -> new Reservation(firstCustomer, table, date, start, end,
                        0, ReservationStatus.PENDING), "Нуль гостей");
        expectThrows(IllegalArgumentException.class,
                () -> new Reservation(firstCustomer, table, date, start, end,
                        7, ReservationStatus.PENDING), "Гостей більше місткості");
        expectThrows(IllegalArgumentException.class,
                () -> new Reservation(firstCustomer, table, date, end, start,
                        2, ReservationStatus.PENDING), "Завершення раніше початку");
    }

    private static void verifyOrderAndCalculations() {
        Customer customer = new Customer("123", "Test Guest", "test@example.com");
        RestaurantTable table = new RestaurantTable(1, 4, TableZone.BAR);
        Reservation reservation = new Reservation(customer, table,
                LocalDate.of(2026, 12, 5), LocalTime.of(12, 0), LocalTime.of(13, 30),
                3, ReservationStatus.CONFIRMED);

        RestaurantOrder order = new RestaurantOrder("ORD-1", reservation, 1250.0, 150.0);
        check(order.getOrderId().equals("ORD-1"), "Order ID");
        check(order.getReservation() == reservation, "Посилання на бронювання");
        check(order.getTotalAmount() == 1250.0, "Загальна сума");
        check(order.getDiscountAmount() == 150.0, "Початкова знижка");
        check(RestaurantUtils.finalAmount(order) == 1100.0, "Сума після початкової знижки");

        order.setDiscountAmount(175.0);
        check(order.getDiscountAmount() == 175.0, "Зміна знижки");
        check(RestaurantUtils.finalAmount(order) == 1075.0, "Сума після оновленої знижки");
        check(RestaurantUtils.durationMinutes(reservation) == 90L, "Тривалість бронювання");

        RestaurantOrder sameId = new RestaurantOrder("ORD-1", reservation, 500.0, 0.0);
        check(order.equals(sameId), "Identity замовлення за orderId");
        check(order.hashCode() == sameId.hashCode(), "HashCode замовлення");

        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantOrder("   ", reservation, 100.0, 0.0),
                "Порожній номер замовлення");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantOrder("ORD-2", reservation, -1.0, 0.0),
                "Від'ємна сума");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantOrder("ORD-2", reservation, 100.0, 101.0),
                "Знижка більша за суму");
        expectThrows(IllegalArgumentException.class,
                () -> order.setDiscountAmount(-0.01), "Від'ємна знижка");
        expectThrows(IllegalArgumentException.class,
                () -> order.setDiscountAmount(Double.NaN), "NaN для знижки");
        expectThrows(IllegalArgumentException.class,
                () -> new RestaurantOrder("ORD-3", reservation,
                        Double.POSITIVE_INFINITY, 0.0), "Нескінченна сума");
    }

    private static void verifyFormattingAndPackageVisibilityFacade() {
        check(RestaurantUtils.normalize("  one   two  ", "text").equals("one two"),
                "Нормалізація пробілів");
        check(RestaurantUtils.normalizeUpper("  test ", "text").equals("TEST"),
                "Перетворення у верхній регістр");
        check(RestaurantUtils.formatMoney(12.5).equals("12.50"), "Форматування суми");
        expectThrows(IllegalArgumentException.class,
                () -> RestaurantUtils.formatMoney(Double.NaN), "Форматування NaN");
        expectThrows(IllegalArgumentException.class,
                () -> RestaurantUtils.durationMinutes(null), "Null-бронювання для duration");
        expectThrows(IllegalArgumentException.class,
                () -> RestaurantUtils.finalAmount(null), "Null-замовлення для finalAmount");
        check(RestaurantUtils.packagePrivateAccessDemonstration().contains("ValidationHelper"),
                "Демонстрація package-private helpers через фасад");
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError("Перевірка не пройдена: " + description);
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
            throw new AssertionError("Для перевірки '" + description + "' очікувався "
                    + expected.getSimpleName() + ", отримано " + actual, actual);
        }
        throw new AssertionError("Для перевірки '" + description + "' очікувався "
                + expected.getSimpleName() + ", але виняток не виник");
    }
}
