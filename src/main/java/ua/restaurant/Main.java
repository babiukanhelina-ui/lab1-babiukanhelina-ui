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

/** Demonstrates enum types, records, switch expressions and mutable domain classes. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println("ЛАБОРАТОРНА РОБОТА №2 — ENUM, RECORD ТА SWITCH");
        System.out.println("Домен: бронювання столиків у ресторані (варіант 2)");
        System.out.println("====================================================");

        demonstrateRecordCreation();
        demonstrateEnums();
        demonstrateSwitchExpressions();
        demonstrateRecordValidation();
        demonstrateGeneratedRecordMethods();
        demonstrateMutableEntitiesAndCalculations();
        demonstratePackagePrivateAccess();
    }

    private static void demonstrateRecordCreation() {
        System.out.println("\n1. СТВОРЕННЯ RECORD ТА ДОСТУП ДО КОМПОНЕНТІВ");

        Customer customer = new Customer(
                "+380 (50) 123-45-67", "  anhelina   babiuk  ", "Anhelina@MAIL.COM");
        RestaurantTable table = new RestaurantTable(12, 6, TableZone.MAIN_HALL);

        System.out.println("Клієнт: " + customer);
        System.out.println("Телефон через phone(): " + customer.phone());
        System.out.println("Ім'я через name(): " + customer.name());
        System.out.println("Email через email(): " + customer.email());
        System.out.println("Столик: " + table);
        System.out.println("Номер столика: " + table.tableNumber());
        System.out.println("Місткість: " + table.capacity());
        System.out.println("Зона: " + table.zone());
    }

    private static void demonstrateEnums() {
        System.out.println("\n2. ENUM: VALUES(), ВЛАСНЕ ПОЛЕ ТА VALUEOF");

        System.out.println("Усі зони ресторану:");
        for (TableZone zone : TableZone.values()) {
            System.out.println("- " + zone + ": " + zone.getDisplayName());
        }

        System.out.println("Усі статуси бронювання:");
        for (ReservationStatus status : ReservationStatus.values()) {
            System.out.println("- " + status + ", кінцевий статус: " + status.isTerminal());
        }

        try {
            TableZone.valueOf("GARDEN");
        } catch (IllegalArgumentException exception) {
            System.out.println("valueOf для неправильного значення перехоплено: "
                    + exception.getMessage());
        }
    }

    private static void demonstrateSwitchExpressions() {
        System.out.println("\n3. ДВА SWITCH-ВИРАЗИ");
        System.out.println("Опис зони VIP: "
                + RestaurantUtils.zoneDescription(TableZone.VIP));
        System.out.println("Дія для CONFIRMED: "
                + RestaurantUtils.availableAction(ReservationStatus.CONFIRMED));
    }

    private static void demonstrateRecordValidation() {
        System.out.println("\n4. ВАЛІДАЦІЯ В КОМПАКТНОМУ КОНСТРУКТОРІ");
        runInvalidCase("Номер столика поза діапазоном",
                () -> new RestaurantTable(0, 4, TableZone.VIP));
        runInvalidCase("Порожній телефон клієнта",
                () -> new Customer("   ", "Test User", "test@example.com"));
    }

    private static void demonstrateGeneratedRecordMethods() {
        System.out.println("\n5. ЗГЕНЕРОВАНІ RECORD МЕТОДИ");

        Customer first = new Customer("+380501234567", "Anhelina Babiuk", "a@example.com");
        Customer second = new Customer("+380501234567", "Anhelina Babiuk", "a@example.com");

        System.out.println("Два однакові записи через equals(): " + first.equals(second));
        System.out.println("Однакові hashCode(): " + (first.hashCode() == second.hashCode()));
        System.out.println("Згенерований toString(): " + first);
    }

    private static void demonstrateMutableEntitiesAndCalculations() {
        System.out.println("\n6. КЛАСИ ЗІ ЗМІНЮВАНИМ СТАНОМ ТА ОБЧИСЛЕННЯ");

        Customer customer = new Customer(
                "+380501234567", "Anhelina Babiuk", "a@example.com");
        RestaurantTable table = new RestaurantTable(12, 6, TableZone.MAIN_HALL);
        Reservation reservation = new Reservation(
                customer, table, LocalDate.of(2026, 12, 5),
                LocalTime.of(18, 30), LocalTime.of(20, 0), 4,
                ReservationStatus.PENDING);
        reservation.setStatus(ReservationStatus.CONFIRMED);

        RestaurantOrder order = new RestaurantOrder("ORD-501", reservation, 1250.00, 150.00);
        order.setDiscountAmount(175.00);

        System.out.println("Оновлений статус бронювання: " + reservation.getStatus());
        System.out.println("Тривалість бронювання: "
                + RestaurantUtils.durationMinutes(reservation) + " хв.");
        System.out.println("Сума після знижки: "
                + RestaurantUtils.formatMoney(RestaurantUtils.finalAmount(order)) + " грн.");
        System.out.println("Замовлення: " + order);
    }

    private static void demonstratePackagePrivateAccess() {
        System.out.println("\n7. ДОСТУП ДО PACKAGE-PRIVATE HELPERS");
        System.out.println(RestaurantUtils.packagePrivateAccessDemonstration());
    }

    private static void runInvalidCase(String title, Runnable action) {
        try {
            action.run();
            System.out.println("[ПОМИЛКА] " + title + ": виняток не виник");
        } catch (IllegalArgumentException exception) {
            System.out.println("[OK] " + title + " -> " + exception.getMessage());
        }
    }
}
