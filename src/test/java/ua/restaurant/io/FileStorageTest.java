package ua.restaurant.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.restaurant.model.Customer;
import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class FileStorageTest {
    @TempDir
    Path tempDir;

    @Test
    void jsonSaveAndLoadReturnEqualTableList() throws Exception {
        FileStorage<RestaurantTable> storage = new FileStorage<>(RestaurantTable.class);
        List<RestaurantTable> input = List.of(
                new RestaurantTable(1, 4, TableZone.VIP),
                new RestaurantTable(2, 6, TableZone.TERRACE));
        Path file = tempDir.resolve("tables.json");

        storage.save(file, input);

        assertEquals(input, storage.load(file));
    }

    @Test
    void yamlSaveAndLoadPreserveNestedOrderData() throws Exception {
        FileStorage<RestaurantOrder> storage = new FileStorage<>(RestaurantOrder.class);
        RestaurantOrder input = sampleOrder("ORD-101");
        Path file = tempDir.resolve("orders.yaml");

        storage.save(file, List.of(input));
        RestaurantOrder restored = storage.load(file).get(0);

        assertEquals(input.getOrderId(), restored.getOrderId());
        assertEquals(input.getReservation(), restored.getReservation());
        assertEquals(input.getTotalAmount(), restored.getTotalAmount(), 0.0001);
        assertEquals(input.getDiscountAmount(), restored.getDiscountAmount(), 0.0001);
    }

    @Test
    void datesAreSerializedAsIsoStrings() throws Exception {
        FileStorage<RestaurantOrder> storage = new FileStorage<>(RestaurantOrder.class);
        Path file = tempDir.resolve("date.json");

        storage.save(file, List.of(sampleOrder("ORD-102")));

        String content = Files.readString(file);
        assertTrue(content.contains("\"reservationDate\" : \"2026-11-20\"")
                || content.contains("\"reservationDate\": \"2026-11-20\""));
    }

    @Test
    void yamlDatesAreSerializedAsIsoStrings() throws Exception {
        FileStorage<RestaurantOrder> storage = new FileStorage<>(RestaurantOrder.class);
        Path file = tempDir.resolve("date.yaml");

        storage.save(file, List.of(sampleOrder("ORD-103")));

        assertTrue(Files.readString(file).contains("2026-11-20"));
    }

    @Test
    void unknownExtensionIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> DataFormat.fromPath(Path.of("records.csv")));
    }

    @Test
    void ymlExtensionIsSupported() {
        assertEquals(DataFormat.YAML, DataFormat.fromPath(Path.of("records.yml")));
    }

    @Test
    void oneStorageInstanceSupportsBothJsonAndYaml() throws Exception {
        FileStorage<RestaurantTable> storage = new FileStorage<>(RestaurantTable.class);
        List<RestaurantTable> input = List.of(new RestaurantTable(8, 4, TableZone.BAR));
        Path jsonFile = tempDir.resolve("same-instance.json");
        Path yamlFile = tempDir.resolve("same-instance.yaml");

        storage.save(jsonFile, input);
        storage.save(yamlFile, input);

        assertEquals(input, storage.load(jsonFile));
        assertEquals(input, storage.load(yamlFile));
    }

    private static RestaurantOrder sampleOrder(String id) {
        Customer customer = new Customer("+380501234567", "Test Guest", "test@example.com");
        RestaurantTable table = new RestaurantTable(12, 4, TableZone.VIP);
        Reservation reservation = new Reservation(customer, table,
                LocalDate.of(2026, 11, 20), LocalTime.of(18, 0),
                LocalTime.of(19, 30), 2, ReservationStatus.CONFIRMED);
        return new RestaurantOrder(id, reservation, 500.0, 50.0);
    }
}
