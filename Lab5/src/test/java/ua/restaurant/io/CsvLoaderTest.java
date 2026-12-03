package ua.restaurant.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.restaurant.exception.InvalidDataException;
import ua.restaurant.model.Customer;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvLoaderTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void createsRestaurantTableFromValidCsvRow() throws InvalidDataException {
        RestaurantTable table = RestaurantTableCsvLoader.parseRow("12,6,main_hall", 2);

        assertEquals(12, table.tableNumber());
        assertEquals(6, table.capacity());
        assertEquals(TableZone.MAIN_HALL, table.zone());
    }

    @Test
    void createsCustomerFromValidCsvRowAndNormalizesValues() throws InvalidDataException {
        Customer customer = CustomerCsvLoader.parseRow(
                "+380 (50) 123-45-67,  olena hnatiuk  ,OLENA@EXAMPLE.COM", 2);

        assertEquals("+380501234567", customer.phone());
        assertEquals("Olena Hnatiuk", customer.name());
        assertEquals("olena@example.com", customer.email());
    }

    @Test
    void wrapsInvalidNumericTableDataInInvalidDataException() {
        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> RestaurantTableCsvLoader.parseRow("abc,4,VIP", 7));

        assertTrue(exception.getMessage().contains("Рядок 7"));
        assertTrue(exception.getCause() instanceof NumberFormatException);
    }

    @Test
    void rejectsCsvRowWithWrongNumberOfColumns() {
        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> RestaurantTableCsvLoader.parseRow("1,4,VIP,EXTRA", 3));

        assertTrue(exception.getMessage().contains("очікується 3 колонки"));
    }

    @Test
    void wrapsCustomerDomainValidationInInvalidDataException() {
        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> CustomerCsvLoader.parseRow("+380501234567,Olena,invalid-email", 4));

        assertTrue(exception.getMessage().contains("Рядок 4"));
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
    }

    @Test
    void skipsInvalidTableRowsAndContinuesReading() throws IOException, InvalidDataException {
        Path csv = temporaryDirectory.resolve("tables.csv");
        Files.writeString(csv, "tableNumber,capacity,zone\n"
                + "1,4,MAIN_HALL\n"
                + "abc,4,VIP\n"
                + "2,6,TERRACE\n");

        List<RestaurantTable> result = new RestaurantTableCsvLoader().load(csv);

        assertEquals(2, result.size());
        assertEquals(1, result.get(0).tableNumber());
        assertEquals(2, result.get(1).tableNumber());
    }

    @Test
    void skipsInvalidCustomerRowsAndContinuesReading() throws IOException, InvalidDataException {
        Path csv = temporaryDirectory.resolve("customers.csv");
        Files.writeString(csv, "phone,name,email\n"
                + "+380501111111,Olena,olena@example.com\n"
                + ",No Phone,no-phone@example.com\n"
                + "+380502222222,Andrii,andrii@example.com\n");

        List<Customer> result = new CustomerCsvLoader().load(csv);

        assertEquals(2, result.size());
        assertEquals("Olena", result.get(0).name());
        assertEquals("Andrii", result.get(1).name());
    }

    @Test
    void reportsMissingCsvFile() {
        Path missing = temporaryDirectory.resolve("missing.csv");

        assertThrows(NoSuchFileException.class,
                () -> new RestaurantTableCsvLoader().load(missing));
    }

    @Test
    void rejectsUnexpectedCsvHeader() throws IOException {
        Path csv = temporaryDirectory.resolve("bad-header.csv");
        Files.writeString(csv, "wrong,header,values\n1,4,VIP\n");

        assertThrows(InvalidDataException.class,
                () -> new RestaurantTableCsvLoader().load(csv));
    }

    @Test
    void returnsAnImmutableListOfLoadedTables() throws IOException, InvalidDataException {
        Path csv = temporaryDirectory.resolve("immutable.csv");
        Files.writeString(csv, "tableNumber,capacity,zone\n1,4,VIP\n");

        List<RestaurantTable> result = new RestaurantTableCsvLoader().load(csv);

        assertThrows(UnsupportedOperationException.class,
                () -> result.add(new RestaurantTable(2, 4, TableZone.BAR)));
    }
}
