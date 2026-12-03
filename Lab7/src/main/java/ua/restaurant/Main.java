package ua.restaurant;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import ua.restaurant.api.ApiServer;
import ua.restaurant.api.JsonSupport;
import ua.restaurant.io.DataLoader;
import ua.restaurant.io.FileStorage;
import ua.restaurant.io.LoadResult;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.repository.RestaurantOrderRepository;
import ua.restaurant.repository.RestaurantTableRepository;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;

public final class Main {
    private Main() {}
    public static void main(String[] args) throws Exception {
        Properties properties = new Properties();
        try (InputStream input = Main.class.getResourceAsStream("/app.properties")) {
            if (input == null) throw new IllegalStateException("app.properties not found");
            properties.load(input);
        }
        int configuredPort = Integer.parseInt(properties.getProperty("server.port", "8080"));
        Path tablesPath = Path.of(properties.getProperty("tables.path"));
        Path ordersPath = Path.of(properties.getProperty("orders.path"));
        Path savedTables = Path.of(properties.getProperty("saved.tables.path"));
        Path savedOrders = Path.of(properties.getProperty("saved.orders.path"));
        RestaurantTableRepository tables = new RestaurantTableRepository();
        RestaurantOrderRepository orders = new RestaurantOrderRepository();
        var factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();
            LoadResult tableResult = new DataLoader<>(RestaurantTable.class, validator, tables, RestaurantTable::identity).load(tablesPath);
            LoadResult orderResult = new DataLoader<>(RestaurantOrder.class, validator, orders, RestaurantOrder::getOrderId).load(ordersPath);
            System.out.printf("Столики: прочитано %d, додано %d, відхилено %d%n",
                    tableResult.readCount(), tableResult.addedCount(), tableResult.rejected().size());
            System.out.printf("Замовлення: прочитано %d, додано %d, відхилено %d%n",
                    orderResult.readCount(), orderResult.addedCount(), orderResult.rejected().size());
            ApiServer server = new ApiServer(configuredPort, tables, orders, new JsonSupport(validator));
            server.start();
            System.out.println("REST API запущено: http://localhost:" + server.port());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    server.stop();
                    new FileStorage<>(RestaurantTable.class).save(savedTables, tables.findAll());
                    new FileStorage<>(RestaurantOrder.class).save(savedOrders, orders.findAll());
                    System.out.println("Дані збережено.");
                } catch (Exception exception) {
                    System.err.println("Не вдалося зберегти дані: " + exception.getMessage());
                } finally {
                    factory.close();
                }
            }));
    }
}
