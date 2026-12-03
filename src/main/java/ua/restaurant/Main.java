package ua.restaurant;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.io.AppProperties;
import ua.restaurant.io.DataLoader;
import ua.restaurant.io.FileStorage;
import ua.restaurant.io.LoadResult;
import ua.restaurant.model.Customer;
import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;
import ua.restaurant.repository.RestaurantOrderRepository;
import ua.restaurant.repository.RestaurantTableRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Properties;

public final class Main {
    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    private Main() { }

    public static void main(String[] args) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = Main.class.getResourceAsStream("/app.properties")) {
            if (input == null) {
                throw new IOException("Missing resource: app.properties");
            }
            properties.load(input);
            LOGGER.info("Loaded application configuration from app.properties.");
        }

        AppProperties config = new AppProperties(properties);
        var tablesPath = config.path("tables.path");
        var ordersPath = config.path("orders.path");
        var brokenPath = config.path("broken.path");
        var savedPath = config.path("saved.path");

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            RestaurantTableRepository tables = new RestaurantTableRepository();
            RestaurantOrderRepository orders = new RestaurantOrderRepository();

            LoadResult tableResult = new DataLoader<>(
                    RestaurantTable.class, validator, tables, RestaurantTable::identity).load(tablesPath);
            LoadResult orderResult = new DataLoader<>(
                    RestaurantOrder.class, validator, orders, RestaurantOrder::getOrderId).load(ordersPath);

            printSummary("Столики", tableResult);
            printSummary("Замовлення", orderResult);

            LoadResult brokenResult = new DataLoader<>(
                    RestaurantTable.class, validator, tables, RestaurantTable::identity).load(brokenPath);
            printSummary("Пошкоджений файл", brokenResult);

            Reservation demoReservation = new Reservation(
                    new Customer("+380501234567", "Demo Guest", "demo@example.com"),
                    new RestaurantTable(199, 4, TableZone.VIP),
                    LocalDate.now(), LocalTime.of(18, 0), LocalTime.of(19, 30),
                    2, ReservationStatus.CONFIRMED);
            orders.add(new RestaurantOrder("ORD-DEMO", demoReservation, 450.00, 25.00));
            LOGGER.info("Added demonstration order ORD-DEMO before saving.");

            FileStorage<RestaurantOrder> storage = new FileStorage<>(RestaurantOrder.class);
            List<RestaurantOrder> beforeSave = orders.findAll();
            storage.save(savedPath, beforeSave);
            List<RestaurantOrder> afterLoad = storage.load(savedPath);

            boolean sameContent = beforeSave.equals(afterLoad)
                    && beforeSave.size() == afterLoad.size()
                    && beforeSave.stream().allMatch(original -> {
                        RestaurantOrder restored = afterLoad.stream()
                                .filter(item -> item.getOrderId().equals(original.getOrderId()))
                                .findFirst().orElse(null);
                        return restored != null
                                && original.getReservation().equals(restored.getReservation())
                                && Double.compare(original.getTotalAmount(), restored.getTotalAmount()) == 0
                                && Double.compare(original.getDiscountAmount(), restored.getDiscountAmount()) == 0;
                    });
            System.out.println("Повторне завантаження збереженого файлу: "
                    + (sameContent ? "вміст збігається" : "виявлено розбіжності"));
        }
    }

    private static void printSummary(String label, LoadResult result) {
        System.out.printf("%s: прочитано %d, додано %d, відхилено %d%n",
                label, result.readCount(), result.addedCount(), result.rejected().size());
        result.rejected().forEach(item -> System.out.printf("Запис %d, поле %s: %s%n",
                item.recordNumber(), item.field(), item.message()));
    }
}
