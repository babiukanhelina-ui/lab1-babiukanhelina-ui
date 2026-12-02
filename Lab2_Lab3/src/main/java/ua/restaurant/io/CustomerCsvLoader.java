package ua.restaurant.io;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.exception.InvalidDataException;
import ua.restaurant.model.Customer;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Reads independent Customer records from a UTF-8 CSV file. */
public final class CustomerCsvLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomerCsvLoader.class);
    private static final String EXPECTED_HEADER = "phone,name,email";

    /**
     * Loads valid rows. A malformed data row is logged and skipped; file-level errors are rethrown.
     *
     * @param path CSV file path
     * @return immutable list of successfully created records
     * @throws IOException when the file cannot be read
     * @throws InvalidDataException when the CSV header is missing or invalid
     */
    public List<Customer> load(Path path) throws IOException, InvalidDataException {
        Objects.requireNonNull(path, "Шлях до CSV-файлу не може бути null");
        List<Customer> customers = new ArrayList<>();
        int skippedRows = 0;
        LOGGER.info("Початок читання CSV з клієнтами: {}", path);

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !EXPECTED_HEADER.equals(header.strip())) {
                throw new InvalidDataException(
                        "Некоректний заголовок CSV з клієнтами. Очікується: " + EXPECTED_HEADER);
            }

            String rawLine;
            int lineNumber = 1;
            while ((rawLine = reader.readLine()) != null) {
                lineNumber++;
                if (rawLine.isBlank()) {
                    skippedRows++;
                    LOGGER.warn("CSV з клієнтами: порожній рядок {} пропущено", lineNumber);
                    continue;
                }

                try {
                    Customer customer = parseRow(rawLine, lineNumber);
                    customers.add(customer);
                    LOGGER.info("Створено об'єкт Customer з рядка {}: {}", lineNumber, customer);
                } catch (InvalidDataException exception) {
                    skippedRows++;
                    LOGGER.warn("CSV з клієнтами: рядок {} пропущено: {}",
                            lineNumber, exception.getMessage(), exception);
                }
            }

            LOGGER.info("Читання CSV з клієнтами успішно завершено: завантажено {}, пропущено {}",
                    customers.size(), skippedRows);
            return List.copyOf(customers);
        } catch (NoSuchFileException exception) {
            LOGGER.error("CSV-файл з клієнтами не знайдено: {}", path, exception);
            throw exception;
        } catch (IOException | SecurityException exception) {
            LOGGER.error("Не вдалося прочитати CSV-файл з клієнтами: {}", path, exception);
            throw exception;
        } catch (InvalidDataException exception) {
            LOGGER.error("CSV-файл з клієнтами має некоректну структуру: {}", path, exception);
            throw exception;
        } finally {
            LOGGER.info("Завершено спробу читання CSV з клієнтами: {}", path);
        }
    }

    /** Parses a single CSV row and converts domain validation errors to InvalidDataException. */
    public static Customer parseRow(String rawLine, int lineNumber) throws InvalidDataException {
        if (rawLine == null) {
            throw new InvalidDataException("Рядок " + lineNumber + ": значення рядка відсутнє");
        }
        String[] columns = rawLine.split(",", -1);
        if (columns.length != 3) {
            throw new InvalidDataException("Рядок " + lineNumber
                    + ": очікується 3 колонки (phone,name,email), отримано " + columns.length);
        }

        try {
            return new Customer(columns[0].strip(), columns[1].strip(), columns[2].strip());
        } catch (IllegalArgumentException exception) {
            throw new InvalidDataException(
                    "Рядок " + lineNumber + ": некоректні дані клієнта — "
                            + exception.getMessage(), exception);
        }
    }
}
