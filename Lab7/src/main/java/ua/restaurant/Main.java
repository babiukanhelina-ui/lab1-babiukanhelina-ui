package ua.restaurant;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;
import ua.restaurant.api.ApiServer;
import ua.restaurant.api.JsonSupport;
import ua.restaurant.io.AppProperties;
import ua.restaurant.io.DataLoader;
import ua.restaurant.io.FileStorage;
import ua.restaurant.io.LoadResult;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.repository.RestaurantOrderRepository;
import ua.restaurant.repository.RestaurantTableRepository;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        Properties properties = new Properties();
        try (InputStream input = Main.class.getResourceAsStream("/app.properties")) {
            if (input == null) {
                throw new IllegalStateException("app.properties not found");
            }
            properties.load(input);
        }

        AppProperties appProperties = new AppProperties(properties);
        int configuredPort = Integer.parseInt(properties.getProperty("server.port", "8080"));
        Path tablesPath = appProperties.path("tables.path");
        Path ordersPath = appProperties.path("orders.path");
        Path savedTables = appProperties.path("saved.tables.path");
        Path savedOrders = appProperties.path("saved.orders.path");

        RestaurantTableRepository tables = new RestaurantTableRepository();
        RestaurantOrderRepository orders = new RestaurantOrderRepository();
        var validatorFactory = Validation.buildDefaultValidatorFactory();
        Validator validator = validatorFactory.getValidator();

        LoadResult tableResult = new DataLoader<>(
                RestaurantTable.class, validator, tables, RestaurantTable::identity).load(tablesPath);
        LoadResult orderResult = new DataLoader<>(
                RestaurantOrder.class, validator, orders, RestaurantOrder::getOrderId).load(ordersPath);

        printLoadSummary("Столики", tableResult);
        printLoadSummary("Замовлення", orderResult);

        ApiServer server = new ApiServer(
                configuredPort, tables, orders, new JsonSupport(validator));
        try {
            server.start();
            System.out.println("REST API запущено: http://localhost:" + server.port());
        } catch (Exception exception) {
            validatorFactory.close();
            throw exception;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                server.stop();
                new FileStorage<>(RestaurantTable.class).save(savedTables, tables.findAll());
                new FileStorage<>(RestaurantOrder.class).save(savedOrders, orders.findAll());
                System.out.println("Дані збережено.");
            } catch (Exception exception) {
                System.err.println("Не вдалося зберегти дані: " + exception.getMessage());
            } finally {
                validatorFactory.close();
            }
        }, "restaurant-api-shutdown"));
    }

    private static void printLoadSummary(String label, LoadResult result) {
        System.out.printf("%s: прочитано %d, додано %d, відхилено %d%n",
                label, result.readCount(), result.addedCount(), result.rejected().size());
    }
}
