package ua.restaurant.io;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.repository.RestaurantTableRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.*;

class DataLoaderTest {
    @TempDir
    Path tempDir;
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void invalidRecordsAreRejectedAndOnlyValidRecordsAreAdded() throws Exception {
        Path file = tempDir.resolve("invalid.json");
        Files.writeString(file, """
                [
                  {"tableNumber":1,"capacity":4,"zone":"VIP"},
                  {"tableNumber":0,"capacity":4,"zone":"VIP"},
                  {"tableNumber":2,"capacity":0,"zone":"BAR"}
                ]
                """);
        RestaurantTableRepository repository = new RestaurantTableRepository();

        LoadResult result = new DataLoader<>(RestaurantTable.class, validator,
                repository, RestaurantTable::identity).load(file);

        assertEquals(3, result.readCount());
        assertEquals(1, result.addedCount());
        assertEquals(2, result.rejected().size());
        assertEquals(1, repository.size());
    }

    @Test
    void duplicateIdentityIsRejectedInsteadOfEscapingAsException() throws Exception {
        Path file = tempDir.resolve("duplicates.json");
        Files.writeString(file, """
                [
                  {"tableNumber":1,"capacity":4,"zone":"VIP"},
                  {"tableNumber":1,"capacity":6,"zone":"BAR"}
                ]
                """);
        RestaurantTableRepository repository = new RestaurantTableRepository();

        LoadResult result = new DataLoader<>(RestaurantTable.class, validator,
                repository, RestaurantTable::identity).load(file);

        assertEquals(1, result.addedCount());
        assertEquals(1, result.rejected().size());
        assertEquals("identity", result.rejected().get(0).field());
    }

    @Test
    void brokenAndMissingFilesAreReturnedAsRejectedFileResults() throws Exception {
        Path broken = tempDir.resolve("broken.json");
        Files.writeString(broken, "[{ broken");
        RestaurantTableRepository repository = new RestaurantTableRepository();
        DataLoader<RestaurantTable> loader = new DataLoader<>(
                RestaurantTable.class, validator, repository, RestaurantTable::identity);

        assertEquals(1, loader.load(broken).rejected().size());
        assertEquals(1, loader.load(tempDir.resolve("missing.json")).rejected().size());
    }

    @Test
    void nullRecordIsRejectedWithoutStoppingOtherRecords() throws Exception {
        Path file = tempDir.resolve("null-record.json");
        Files.writeString(file, """
                [
                  {"tableNumber":1,"capacity":4,"zone":"VIP"},
                  null,
                  {"tableNumber":2,"capacity":6,"zone":"BAR"}
                ]
                """);
        RestaurantTableRepository repository = new RestaurantTableRepository();

        LoadResult result = new DataLoader<>(RestaurantTable.class, validator,
                repository, RestaurantTable::identity).load(file);

        assertEquals(3, result.readCount());
        assertEquals(2, result.addedCount());
        assertEquals(1, result.rejected().size());
    }

    @Test
    void yamlFileIsValidatedRecordByRecord() throws Exception {
        Path file = tempDir.resolve("tables.yaml");
        new FileStorage<>(RestaurantTable.class).save(file, java.util.List.of(
                new RestaurantTable(3, 4, ua.restaurant.model.TableZone.VIP),
                new RestaurantTable(4, 0, ua.restaurant.model.TableZone.BAR)));
        RestaurantTableRepository repository = new RestaurantTableRepository();

        LoadResult result = new DataLoader<>(RestaurantTable.class, validator,
                repository, RestaurantTable::identity).load(file);

        assertEquals(2, result.readCount());
        assertEquals(1, result.addedCount());
        assertEquals(1, result.rejected().size());
    }

    @Test
    void missingPropertyErrorContainsKeyName() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new AppProperties(new Properties()).path("tables.path"));
        assertTrue(exception.getMessage().contains("tables.path"));
    }
}
