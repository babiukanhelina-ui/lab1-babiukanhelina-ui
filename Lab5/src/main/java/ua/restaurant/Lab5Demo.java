package ua.restaurant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.model.Customer;
import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;
import ua.restaurant.repository.RestaurantOrderRepository;
import ua.restaurant.repository.RestaurantTableRepository;
import ua.restaurant.repository.SortOrder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Demonstrates the sorting, searching, grouping, and aggregation features of Lab 5.
 */
public final class Lab5Demo {

    private static final Logger LOGGER = LoggerFactory.getLogger(Lab5Demo.class);

    private Lab5Demo() {
        // Utility class.
    }

    /**
     * Runs all Lab 5 demonstrations.
     */
    public static void run() {
        System.out.println("\n====================================================");
        System.out.println("ЛАБОРАТОРНА РОБОТА № 5 — COMPARABLE, COMPARATOR ТА STREAM API");
        System.out.println("====================================================");

        RestaurantTableRepository tableRepository = new RestaurantTableRepository();
        RestaurantOrderRepository orderRepository = new RestaurantOrderRepository();

        List<RestaurantTable> tables = List.of(
                new RestaurantTable(1, 4, TableZone.MAIN_HALL),
                new RestaurantTable(2, 2, TableZone.TERRACE),
                new RestaurantTable(3, 8, TableZone.VIP),
                new RestaurantTable(4, 4, TableZone.BAR),
                new RestaurantTable(5, 6, TableZone.VIP),
                new RestaurantTable(6, 4, TableZone.MAIN_HALL));
        tableRepository.addAll(tables);

        List<RestaurantOrder> orders = List.of(
                createOrder("ORD-100", tables.get(0), LocalDate.of(2026, 12, 5),
                        LocalTime.of(18, 0), 1200.10, 100.0),
                createOrder("ORD-101", tables.get(1), LocalDate.of(2026, 12, 5),
                        LocalTime.of(19, 0), 1200.55, 150.0),
                createOrder("ORD-102", tables.get(2), LocalDate.of(2026, 12, 6),
                        LocalTime.of(18, 0), 999.90, 50.0),
                createOrder("ORD-103", tables.get(3), LocalDate.of(2026, 12, 5),
                        LocalTime.of(20, 0), 100.20, 5.0),
                createOrder("ORD-104", tables.get(4), LocalDate.of(2026, 12, 7),
                        LocalTime.of(17, 0), 100.80, 10.0),
                createOrder("ORD-105", tables.get(5), LocalDate.of(2026, 12, 6),
                        LocalTime.of(17, 0), 1250.25, 200.0));
        orderRepository.addAll(orders);

        demonstrateTableSorting(tableRepository);
        demonstrateOrderSorting(orderRepository);
        demonstrateTreeSet(tables);
        demonstrateTableSearch(tableRepository);
        demonstrateOrderSearch(orderRepository);
        demonstrateGroupingAndAggregation(tableRepository, orderRepository);
        demonstrateEmptyAggregation();
        demonstrateSingleUseStream(tableRepository);

        LOGGER.info("Lab 5 demonstration completed");
        System.out.println("Демонстрацію лабораторної роботи № 5 завершено.");
    }

    private static void demonstrateTableSorting(RestaurantTableRepository repository) {
        System.out.println("\n1. СОРТУВАННЯ СТОЛИКІВ");
        System.out.println("Природний порядок: " + repository.sortByNaturalOrder());
        System.out.println("За місткістю за зростанням: " + repository.sortByCapacityAscending());
        System.out.println("За місткістю та зоною за спаданням: "
                + repository.sortByCapacityDescendingThenZone());
        System.out.println("За ідентифікатором ASC: "
                + repository.findAllSortedByIdentity(SortOrder.ASC));
        System.out.println("За ідентифікатором DESC: "
                + repository.findAllSortedByIdentity(SortOrder.DESC));
    }

    private static void demonstrateOrderSorting(RestaurantOrderRepository repository) {
        System.out.println("\n2. СОРТУВАННЯ ЗАМОВЛЕНЬ");
        System.out.println("Природний порядок за номером: " + repository.sortByNaturalOrder());
        System.out.println("За сумою за зростанням: " + repository.sortByTotalAmountAscending());
        System.out.println("За датою та сумою за спаданням: "
                + repository.sortByDateThenAmountDescending());
        System.out.println("За ідентифікатором ASC: "
                + repository.findAllSortedByIdentity(SortOrder.ASC));
        System.out.println("За ідентифікатором DESC: "
                + repository.findAllSortedByIdentity(SortOrder.DESC));
    }

    private static void demonstrateTreeSet(List<RestaurantTable> tables) {
        System.out.println("\n3. TREESET ІЗ ВЛАСНИМ КОМПАРАТОРОМ");
        TreeSet<RestaurantTable> tablesByCapacity =
                new TreeSet<>(Comparator.comparingInt(RestaurantTable::capacity));
        tablesByCapacity.add(tables.get(0));
        tablesByCapacity.add(tables.get(3));
        System.out.println("Два різні столики з однаковою місткістю: "
                + tables.get(0) + " та " + tables.get(3));
        System.out.println("Кількість елементів у TreeSet: " + tablesByCapacity.size());
        LOGGER.info("TreeSet capacity-only comparator retained {} of 2 different tables",
                tablesByCapacity.size());
    }

    private static void demonstrateTableSearch(RestaurantTableRepository repository) {
        System.out.println("\n4. ПОШУК СТОЛИКІВ ЧЕРЕЗ STREAM API");
        System.out.println("Пошук за назвою зони VIP: " + repository.findByZoneName("VIP", 10));
        System.out.println("Пошук за діапазоном місткості 3–6: "
                + repository.findByCapacityRange(3, 6, 10));
        System.out.println("Пошук за двома умовами (MAIN_HALL та місткість від 4): "
                + repository.findByZoneAndMinimumCapacity(TableZone.MAIN_HALL, 4, 10));
        System.out.println("Номери столиків у VIP-зоні: "
                + repository.findTableNumbersByZone(TableZone.VIP, 10));
        System.out.println("Пошук одного столика № 999: "
                + repository.findFirstByTableNumber(999)
                        .map(RestaurantTable::toString).orElse("Столик не знайдено"));
    }

    private static void demonstrateOrderSearch(RestaurantOrderRepository repository) {
        System.out.println("\n5. ПОШУК ЗАМОВЛЕНЬ ЧЕРЕЗ STREAM API");
        System.out.println("Пошук за частиною номера ORD-10: "
                + repository.findByOrderIdPart("ORD-10", 10));
        System.out.println("Пошук за діапазоном суми 1000–1250: "
                + repository.findByTotalAmountRange(1000.0, 1250.0, 10));
        System.out.println("Пошук за двома умовами (сума від 1000 та знижка до 150): "
                + repository.findByAmountAndDiscountConditions(1000.0, 150.0, 10));
        System.out.println("Унікальні дати бронювань у вибраному діапазоні сум: "
                + repository.findDistinctReservationDatesInAmountRange(100.0, 1300.0, 10));
        System.out.println("Пошук відсутнього замовлення: "
                + repository.findFirstByOrderIdPart("MISSING").map(RestaurantOrder::getOrderId)
                        .orElse("Замовлення не знайдено"));
    }

    private static void demonstrateGroupingAndAggregation(
            RestaurantTableRepository tableRepository,
            RestaurantOrderRepository orderRepository) {
        System.out.println("\n6. ГРУПУВАННЯ ТА АГРЕГАЦІЯ");
        System.out.println("Столики за зонами:");
        tableRepository.groupByZone().forEach((zone, groupedTables) ->
                System.out.println(zone + ": " + groupedTables));
        System.out.println("Кількість столиків у зонах: " + tableRepository.countByZone());
        System.out.println("Статистика місткості столиків: " + tableRepository.capacityStatistics());

        System.out.println("Замовлення за датами:");
        orderRepository.groupByReservationDate().forEach((date, groupedOrders) ->
                System.out.println(date + ": " + groupedOrders));
        System.out.println("Кількість замовлень за датами: "
                + orderRepository.countByReservationDate());
        System.out.println("Загальна сума всіх замовлень: "
                + String.format(Locale.US, "%.2f", orderRepository.totalAmountSum()));
        System.out.println("Статистика сум замовлень: " + orderRepository.totalAmountStatistics());
    }

    private static void demonstrateEmptyAggregation() {
        RestaurantOrderRepository emptyRepository = new RestaurantOrderRepository();
        System.out.println("\n7. АГРЕГАЦІЯ ДЛЯ ПОРОЖНЬОГО РЕПОЗИТОРІЮ");
        System.out.println("Сума замовлень у порожньому репозиторії: "
                + String.format(Locale.US, "%.2f", emptyRepository.totalAmountSum()));
        System.out.println("Статистика порожнього репозиторію: "
                + emptyRepository.totalAmountStatistics());
        System.out.println("Optional для відсутнього об'єкта: "
                + emptyRepository.findFirstByOrderIdPart("ORD")
                        .map(RestaurantOrder::getOrderId).orElse("Немає результату"));
    }

    private static void demonstrateSingleUseStream(RestaurantTableRepository repository) {
        System.out.println("\n8. ПОВТОРНЕ ВИКОРИСТАННЯ STREAM");
        Stream<RestaurantTable> oneUseStream = repository.stream();
        System.out.println("Кількість елементів під час першого використання: "
                + oneUseStream.count());
        try {
            oneUseStream.count();
            LOGGER.error("A consumed stream was unexpectedly reusable");
        } catch (IllegalStateException exception) {
            LOGGER.warn("Reusing a consumed stream is not allowed", exception);
            System.out.println("Повторне використання спожитого стріму перехоплено: "
                    + exception.getClass().getSimpleName());
        }
    }

    private static RestaurantOrder createOrder(
            String orderId,
            RestaurantTable table,
            LocalDate date,
            LocalTime startTime,
            double amount,
            double discount) {
        Customer customer = new Customer(
                "+380501234567", "Demo Guest", "demo@example.com");
        Reservation reservation = new Reservation(
                customer,
                table,
                date,
                startTime,
                startTime.plusHours(1),
                Math.min(2, table.capacity()),
                ReservationStatus.CONFIRMED);
        return new RestaurantOrder(orderId, reservation, amount, discount);
    }
}
