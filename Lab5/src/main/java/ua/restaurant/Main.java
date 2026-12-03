package ua.restaurant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.exception.InvalidDataException;
import ua.restaurant.io.CustomerCsvLoader;
import ua.restaurant.io.RestaurantTableCsvLoader;
import ua.restaurant.model.Customer;
import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;
import ua.restaurant.util.RestaurantUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Demonstrates the combined restaurant booking project and Lab 5 repository features. */
public final class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    private Main() {
        // No instances.
    }

    public static void main(String[] args) {
        LOGGER.info("Запуск демонстраційного застосунку лабораторних робіт № 2, № 3, № 4 та № 5");
        demonstrateLab2();
        demonstrateLab3(args);
        GenericRepositoryDemo.run(args);
        Lab5Demo.run();
        LOGGER.info("Роботу програми успішно завершено");
    }

    private static void demonstrateLab2() {
        System.out.println("====================================================");
        System.out.println("ЛАБОРАТОРНА РОБОТА № 2 — ENUM, RECORD ТА SWITCH");
        System.out.println("Предметна область: бронювання столиків у ресторані");
        System.out.println("Варіант 2");
        System.out.println("====================================================");

        demonstrateRecords();
        demonstrateEnums();
        demonstrateSwitchExpressions();
        demonstrateValidation();
        demonstrateGeneratedRecordMethods();
        demonstrateMutableClassesAndCalculations();
        demonstratePackagePrivateAccess();

        System.out.println("\nДемонстрацію ЛР № 2 завершено.");
    }

    private static void demonstrateLab3(String[] args) {
        System.out.println("\n====================================================");
        System.out.println("ЛАБОРАТОРНА РОБОТА № 3 — ФАЙЛИ, ВИКЛЮЧЕННЯ ТА ЛОГУВАННЯ");
        System.out.println("====================================================");

        Path tablesPath = args.length > 0
                ? Path.of(args[0]) : Path.of("data", "restaurant_tables.csv");
        Path customersPath = args.length > 1
                ? Path.of(args[1]) : Path.of("data", "customers.csv");

        List<RestaurantTable> tables = loadTablesSafely(tablesPath);
        List<Customer> customers = loadCustomersSafely(customersPath);
        LOGGER.info("Підсумок зчитування: столиків={}, клієнтів={}",
                tables.size(), customers.size());
        System.out.println("Завантажено столиків: " + tables.size());
        System.out.println("Завантажено клієнтів: " + customers.size());

        if (!tables.isEmpty()) {
            System.out.println("Перший завантажений столик: " + tables.get(0));
        }
        if (!customers.isEmpty()) {
            System.out.println("Перший завантажений клієнт: " + customers.get(0));
        }

        demonstrateCustomException();
        demonstrateFileExceptions();
        demonstrateDomainException(tables, customers);
    }

    private static List<RestaurantTable> loadTablesSafely(Path path) {
        try {
            return new RestaurantTableCsvLoader().load(path);
        } catch (NoSuchFileException exception) {
            LOGGER.error("Main: файл зі столиками відсутній: {}", path, exception);
        } catch (IOException | SecurityException exception) {
            LOGGER.error("Main: помилка доступу або читання файлу зі столиками: {}", path, exception);
        } catch (InvalidDataException exception) {
            LOGGER.error("Main: некоректна структура файлу зі столиками: {}", path, exception);
        } finally {
            LOGGER.info("Main: операцію завантаження столиків завершено");
        }
        return List.of();
    }

    private static List<Customer> loadCustomersSafely(Path path) {
        try {
            return new CustomerCsvLoader().load(path);
        } catch (NoSuchFileException exception) {
            LOGGER.error("Main: файл з клієнтами відсутній: {}", path, exception);
        } catch (IOException | SecurityException exception) {
            LOGGER.error("Main: помилка доступу або читання файлу з клієнтами: {}", path, exception);
        } catch (InvalidDataException exception) {
            LOGGER.error("Main: некоректна структура файлу з клієнтами: {}", path, exception);
        } finally {
            LOGGER.info("Main: операцію завантаження клієнтів завершено");
        }
        return List.of();
    }

    private static void demonstrateCustomException() {
        try {
            RestaurantTableCsvLoader.parseRow("not-a-number,4,VIP", 100);
            LOGGER.error("Тестові некоректні дані не були відхилені");
        } catch (InvalidDataException exception) {
            LOGGER.warn("Демонстрація власного InvalidDataException: {}",
                    exception.getMessage(), exception);
        }
    }

    private static void demonstrateFileExceptions() {
        try {
            new CustomerCsvLoader().load(Path.of("data", "missing_customers.csv"));
        } catch (NoSuchFileException exception) {
            LOGGER.error("Демонстрація стандартного NoSuchFileException: файл не існує", exception);
        } catch (IOException | SecurityException exception) {
            LOGGER.error("Демонстрація помилки доступу до файлу", exception);
        } catch (InvalidDataException exception) {
            LOGGER.error("Некоректний заголовок демонстраційного CSV", exception);
        }

        try {
            new RestaurantTableCsvLoader().load(Path.of("data"));
        } catch (NoSuchFileException exception) {
            LOGGER.error("Папка для демонстрації файлової помилки не знайдена", exception);
        } catch (IOException | SecurityException exception) {
            LOGGER.error("Демонстрація стандартної помилки читання: передано папку замість файлу",
                    exception);
        } catch (InvalidDataException exception) {
            LOGGER.error("Неочікувана помилка структури під час файлової демонстрації", exception);
        }
    }

    private static void demonstrateDomainException(List<RestaurantTable> tables,
                                                   List<Customer> customers) {
        Customer customer = customers.isEmpty()
                ? new Customer("+380501234567", "Demo Guest", "demo@example.com")
                : customers.get(0);
        RestaurantTable table = tables.isEmpty()
                ? new RestaurantTable(1, 4, TableZone.MAIN_HALL)
                : tables.get(0);
        Reservation reservation = new Reservation(customer, table,
                LocalDate.of(2026, 12, 5), LocalTime.of(18, 0), LocalTime.of(19, 30),
                Math.min(2, table.capacity()), ReservationStatus.PENDING);
        RestaurantOrder order = new RestaurantOrder("LAB3-DEMO", reservation, 800.0, 100.0);

        try {
            order.setDiscountAmount(900.0);
            LOGGER.error("Некоректна знижка не була відхилена");
        } catch (IllegalArgumentException exception) {
            LOGGER.warn("Демонстрація порушення правила предметної області: {}",
                    exception.getMessage(), exception);
        }
    }

    private static void demonstrateRecords() {
        System.out.println("\n1. RECORD: СТВОРЕННЯ ТА ДОСТУП ДО КОМПОНЕНТІВ");

        Customer customer = new Customer(
                "+380 (50) 123-45-67", "  anhelina   babiuk  ", "Anhelina@MAIL.COM");
        RestaurantTable table = new RestaurantTable(12, 6, TableZone.MAIN_HALL);

        System.out.println("Клієнт: " + customer);
        System.out.println("phone(): " + customer.phone());
        System.out.println("name(): " + customer.name());
        System.out.println("email(): " + customer.email());
        System.out.println("Столик: " + table);
        System.out.println("tableNumber(): " + table.tableNumber());
        System.out.println("capacity(): " + table.capacity());
        System.out.println("zone(): " + table.zone());
    }

    private static void demonstrateEnums() {
        System.out.println("\n2. ENUM: VALUES(), ВЛАСНІ ПОЛЯ, == ТА VALUEOF");

        System.out.println("Зони ресторану:");
        for (TableZone zone : TableZone.values()) {
            System.out.println("- " + zone.name() + ": " + zone.getDisplayName());
        }
        System.out.println("Порівняння enum через ==: "
                + (TableZone.VIP == TableZone.valueOf("VIP")));

        System.out.println("Статуси бронювання:");
        for (ReservationStatus status : ReservationStatus.values()) {
            System.out.println("- " + status + ", кінцевий: " + status.isTerminal());
        }
        System.out.println("valueOf(\"CONFIRMED\"): "
                + ReservationStatus.valueOf("CONFIRMED"));

        try {
            TableZone.valueOf("GARDEN");
            System.out.println("[FAIL] Некоректне значення enum не було відхилено.");
        } catch (IllegalArgumentException exception) {
            System.out.println("[OK] Некоректний valueOf перехоплено: "
                    + exception.getMessage());
        }
    }

    private static void demonstrateSwitchExpressions() {
        System.out.println("\n3. SWITCH-ВИРАЗИ");
        System.out.println("Опис VIP-зони: "
                + RestaurantUtils.zoneDescription(TableZone.VIP));
        System.out.println("Дія для CONFIRMED: "
                + RestaurantUtils.availableAction(ReservationStatus.CONFIRMED));
        System.out.println("Дія для COMPLETED: "
                + RestaurantUtils.availableAction(ReservationStatus.COMPLETED));
    }

    private static void demonstrateValidation() {
        System.out.println("\n4. ВАЛІДАЦІЯ У КОМПАКТНИХ КОНСТРУКТОРАХ RECORD");
        runInvalidCase("Номер столика менший за мінімум",
                () -> new RestaurantTable(0, 4, TableZone.VIP));
        runInvalidCase("Місткість більша за максимум",
                () -> new RestaurantTable(12, 21, TableZone.VIP));
        runInvalidCase("Порожній телефон клієнта",
                () -> new Customer("   ", "Test User", "test@example.com"));
        runInvalidCase("Email без символу @",
                () -> new Customer("+380501234567", "Test User", "test.example.com"));

        runInvalidCase("Кількість гостей перевищує місткість столика",
                () -> createReservation(7, ReservationStatus.PENDING));
    }

    private static void demonstrateGeneratedRecordMethods() {
        System.out.println("\n5. АВТОМАТИЧНО ЗГЕНЕРОВАНІ МЕТОДИ RECORD");

        Customer first = new Customer(
                "+380501234567", "Anhelina Babiuk", "a@example.com");
        Customer second = new Customer(
                "+380501234567", "Anhelina Babiuk", "a@example.com");

        System.out.println("equals(): " + first.equals(second));
        System.out.println("Однакові hashCode(): "
                + (first.hashCode() == second.hashCode()));
        System.out.println("toString(): " + first);

        Set<Customer> uniqueCustomers = new HashSet<>();
        uniqueCustomers.add(first);
        uniqueCustomers.add(second);
        System.out.println("Кількість у HashSet після додавання двох однакових records: "
                + uniqueCustomers.size());
    }

    private static void demonstrateMutableClassesAndCalculations() {
        System.out.println("\n6. КЛАСИ ЗІ ЗМІНЮВАНИМ СТАНОМ ТА ОБЧИСЛЕННЯ");

        Customer customer = new Customer(
                "+380501234567", "Anhelina Babiuk", "a@example.com");
        RestaurantTable table = new RestaurantTable(12, 6, TableZone.MAIN_HALL);
        Reservation reservation = new Reservation(
                customer,
                table,
                LocalDate.of(2026, 12, 5),
                LocalTime.of(18, 30),
                LocalTime.of(20, 0),
                4,
                ReservationStatus.PENDING);

        System.out.println("Початковий статус: " + reservation.getStatus());
        reservation.setStatus(ReservationStatus.CONFIRMED);
        System.out.println("Статус після зміни: " + reservation.getStatus());

        RestaurantOrder order = new RestaurantOrder("ORD-501", reservation, 1250.00, 150.00);
        System.out.println("Початкова знижка: "
                + RestaurantUtils.formatMoney(order.getDiscountAmount()));
        order.setDiscountAmount(175.00);
        System.out.println("Знижка після зміни: "
                + RestaurantUtils.formatMoney(order.getDiscountAmount()));

        System.out.println("Тривалість бронювання: "
                + RestaurantUtils.durationMinutes(reservation) + " хв.");
        System.out.println("Сума після знижки: "
                + RestaurantUtils.formatMoney(RestaurantUtils.finalAmount(order)) + " грн.");
        System.out.println("Замовлення: " + order);

        Reservation sameTimeSlot = new Reservation(
                new Customer("+380501111111", "Other Guest", "other@example.com"),
                table,
                LocalDate.of(2026, 12, 5),
                LocalTime.of(18, 30),
                LocalTime.of(20, 0),
                2,
                ReservationStatus.PENDING);
        System.out.println("Два бронювання одного столика на той самий час рівні: "
                + reservation.equals(sameTimeSlot));
    }

    private static void demonstratePackagePrivateAccess() {
        System.out.println("\n7. PACKAGE-PRIVATE ДОПОМІЖНІ КЛАСИ");
        System.out.println(RestaurantUtils.packagePrivateAccessDemonstration());
        System.out.println("Main використовує публічний фасад RestaurantUtils, "
                + "а не звертається безпосередньо до package-private класів.");
    }

    private static Reservation createReservation(int guestCount, ReservationStatus status) {
        Customer customer = new Customer(
                "+380501234567", "Test Guest", "guest@example.com");
        RestaurantTable table = new RestaurantTable(12, 6, TableZone.MAIN_HALL);
        return new Reservation(
                customer,
                table,
                LocalDate.of(2026, 12, 5),
                LocalTime.of(18, 30),
                LocalTime.of(20, 0),
                guestCount,
                status);
    }

    private static void runInvalidCase(String title, Runnable action) {
        try {
            action.run();
            System.out.println("[FAIL] " + title + ": виняток не виник");
        } catch (IllegalArgumentException exception) {
            System.out.println("[OK] " + title + " -> " + exception.getMessage());
        }
    }
}
