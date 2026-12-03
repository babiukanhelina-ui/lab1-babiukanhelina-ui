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
import ua.restaurant.repository.DuplicateIdentityException;
import ua.restaurant.repository.GenericRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Demonstrates generic repositories with the restaurant domain classes from earlier labs.
 */
public final class GenericRepositoryDemo {

    private static final Logger LOGGER = LoggerFactory.getLogger(GenericRepositoryDemo.class);

    private GenericRepositoryDemo() {
        // Utility class.
    }

    /**
     * Runs the Lab 4 demonstration.
     *
     * @param args optional table CSV path followed by customer CSV path
     */
    public static void run(String[] args) {
        System.out.println("\n====================================================");
        System.out.println("ЛАБОРАТОРНА РОБОТА № 4 — GENERICS, REPOSITORY ТА LAMBDA");
        System.out.println("====================================================");

        Path tablesPath = args.length > 0
                ? Path.of(args[0]) : Path.of("data", "restaurant_tables.csv");
        Path customersPath = args.length > 1
                ? Path.of(args[1]) : Path.of("data", "customers.csv");

        demonstrateCustomers(customersPath);
        demonstrateTables(tablesPath);
        demonstrateReservationsAndOrders();
        LOGGER.info("Демонстрацію лабораторної роботи № 4 завершено");
    }

    private static void demonstrateCustomers(Path csvPath) {
        System.out.println("\n1. REPOSITORY ДЛЯ RECORD Customer (ІДЕНТИФІКАТОР — ТЕЛЕФОН)");

        GenericRepository<Customer> repository =
                new GenericRepository<>(Customer.class, customer -> customer.phone());

        List<Customer> csvCustomers;
        try {
            csvCustomers = new CustomerCsvLoader().load(csvPath);
        } catch (IOException | InvalidDataException | SecurityException exception) {
            System.out.println("Не вдалося завантажити клієнтів із CSV: " + exception.getMessage());
            csvCustomers = List.of();
        }

        int duplicateRows = 0;
        for (Customer customer : csvCustomers) {
            try {
                repository.add(customer);
            } catch (DuplicateIdentityException exception) {
                duplicateRows++;
                System.out.println("Дублікат із CSV перехоплено: " + exception.getMessage());
            }
        }

        List<Customer> storedCustomers = repository.findAll();
        System.out.println("Клієнтів у репозиторії: " + repository.size());
        System.out.println("Дублікатів ідентифікатора в CSV: " + duplicateRows);
        printRepositorySample("Перший клієнт у репозиторії", repository);

        if (!storedCustomers.isEmpty()) {
            Customer first = storedCustomers.get(0);
            System.out.println("Пошук наявного клієнта: "
                    + repository.findByIdentity(first.phone()).orElseThrow());
            System.out.println("Пошук відсутнього клієнта: "
                    + repository.findByIdentity("+380000000000"));

            Customer duplicate = new Customer(
                    first.phone(), "Different Customer", "different@example.com");
            try {
                repository.add(duplicate);
            } catch (DuplicateIdentityException exception) {
                System.out.println("add() завершується DuplicateIdentityException: "
                        + exception.getMessage());
            }
            System.out.println("addIfAbsent() для того самого телефону: "
                    + repository.addIfAbsent(duplicate));

            System.out.println("Видалення наявного клієнта: "
                    + repository.removeByIdentity(first.phone()));
            System.out.println("Повторне видалення відсутнього клієнта: "
                    + repository.removeByIdentity(first.phone()));
        } else {
            System.out.println("CSV не містить коректних клієнтів для демонстрації.");
        }
    }

    private static void demonstrateTables(Path csvPath) {
        System.out.println("\n2. REPOSITORY ДЛЯ RECORD RestaurantTable (ІДЕНТИФІКАТОР — НОМЕР)");

        GenericRepository<RestaurantTable> repository =
                new GenericRepository<>(RestaurantTable.class,
                        table -> Integer.toString(table.tableNumber()));

        List<RestaurantTable> tables;
        try {
            tables = new RestaurantTableCsvLoader().load(csvPath);
        } catch (IOException | InvalidDataException | SecurityException exception) {
            System.out.println("Не вдалося завантажити столики із CSV: " + exception.getMessage());
            tables = List.of();
        }

        repository.addAll(tables);
        List<RestaurantTable> storedTables = repository.findAll();
        System.out.println("Столиків у репозиторії: " + repository.size());
        printRepositorySample("Перший столик у репозиторії", repository);

        if (!storedTables.isEmpty()) {
            String firstIdentity = Integer.toString(storedTables.get(0).tableNumber());
            System.out.println("Пошук наявного столика: "
                    + repository.findByIdentity(firstIdentity).orElseThrow());
        }
        System.out.println("Пошук столика з номером 999: "
                + repository.findByIdentity("999"));
    }

    private static void demonstrateReservationsAndOrders() {
        System.out.println("\n3. REPOSITORY ДЛЯ MUTABLE Reservation ТА RestaurantOrder");

        Customer customer = new Customer(
                "+380501234567", "Demo Guest", "demo@example.com");
        RestaurantTable table = new RestaurantTable(99, 4, TableZone.MAIN_HALL);
        Reservation reservation = new Reservation(
                customer, table, LocalDate.of(2026, 12, 5),
                LocalTime.of(18, 0), LocalTime.of(19, 30),
                2, ReservationStatus.PENDING);

        GenericRepository<Reservation> reservationRepository =
                new GenericRepository<>(Reservation.class, item ->
                        item.getTable().tableNumber()
                                + "|" + item.getReservationDate()
                                + "|" + item.getStartTime()
                                + "|" + item.getEndTime());
        reservationRepository.add(reservation);
        printRepositorySample("Зразок бронювання", reservationRepository);

        String reservationId = reservationIdentity(reservation);
        System.out.println("Знайдено бронювання: "
                + reservationRepository.findByIdentity(reservationId).orElseThrow());
        System.out.println("Відсутнє бронювання: "
                + reservationRepository.findByIdentity("missing-reservation"));

        reservation.setStatus(ReservationStatus.CONFIRMED);
        System.out.println("Після зміни статусу бронювання все ще знаходиться: "
                + reservationRepository.findByIdentity(reservationId).isPresent());

        RestaurantOrder order = new RestaurantOrder("ORD-LAB4-001", reservation, 1200.0, 100.0);
        GenericRepository<RestaurantOrder> orderRepository =
                new GenericRepository<>(RestaurantOrder.class, item -> item.getOrderId());
        orderRepository.add(order);
        printRepositorySample("Зразок замовлення", orderRepository);

        System.out.println("Знайдено замовлення: "
                + orderRepository.findByIdentity(order.getOrderId()).orElseThrow());
        System.out.println("Відсутнє замовлення: "
                + orderRepository.findByIdentity("ORD-MISSING"));

        order.setDiscountAmount(150.0);
        System.out.println("Після зміни знижки замовлення все ще знаходиться: "
                + orderRepository.findByIdentity(order.getOrderId()).isPresent());
    }


    /**
     * Prints one sample from any repository whose element type extends E.
     *
     * @param label description displayed before the sample
     * @param repository repository containing elements compatible with E
     * @param <E> upper-bound type of the elements
     */
    private static <E> void printRepositorySample(
            String label, GenericRepository<? extends E> repository) {
        List<? extends E> items = repository.findAll();
        if (items.isEmpty()) {
            System.out.println(label + ": немає елементів");
        } else {
            System.out.println(label + ": " + items.get(0));
        }
    }

    private static String reservationIdentity(Reservation reservation) {
        return reservation.getTable().tableNumber()
                + "|" + reservation.getReservationDate()
                + "|" + reservation.getStartTime()
                + "|" + reservation.getEndTime();
    }
}
