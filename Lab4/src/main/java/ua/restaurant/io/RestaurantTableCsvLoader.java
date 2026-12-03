package ua.restaurant.io;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.exception.InvalidDataException;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Reads independent RestaurantTable records from a UTF-8 CSV file. */
public final class RestaurantTableCsvLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger(RestaurantTableCsvLoader.class);
    private static final String EXPECTED_HEADER = "tableNumber,capacity,zone";

    /**
     * Loads valid rows. A malformed data row is logged and skipped; file-level errors are rethrown.
     *
     * @param path CSV file path
     * @return immutable list of successfully created records
     * @throws IOException when the file cannot be read
     * @throws InvalidDataException when the CSV header is missing or invalid
     */
    public List<RestaurantTable> load(Path path) throws IOException, InvalidDataException {
        Objects.requireNonNull(path, "Шлях до CSV-файлу не може бути null");
        List<RestaurantTable> tables = new ArrayList<>();
        int skippedRows = 0;
        LOGGER.info("Початок читання CSV зі столиками: {}", path);

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !EXPECTED_HEADER.equals(header.strip())) {
                throw new InvalidDataException(
                        "Некоректний заголовок CSV зі столиками. Очікується: " + EXPECTED_HEADER);
            }

            String rawLine;
            int lineNumber = 1;
            while ((rawLine = reader.readLine()) != null) {
                lineNumber++;
                if (rawLine.isBlank()) {
                    skippedRows++;
                    LOGGER.warn("CSV зі столиками: порожній рядок {} пропущено", lineNumber);
                    continue;
                }

                try {
                    RestaurantTable table = parseRow(rawLine, lineNumber);
                    tables.add(table);
                    LOGGER.info("Створено об'єкт RestaurantTable з рядка {}: {}", lineNumber, table);
                } catch (InvalidDataException exception) {
                    skippedRows++;
                    LOGGER.warn("CSV зі столиками: рядок {} пропущено: {}",
                            lineNumber, exception.getMessage(), exception);
                }
            }

            LOGGER.info("Читання CSV зі столиками успішно завершено: завантажено {}, пропущено {}",
                    tables.size(), skippedRows);
            return List.copyOf(tables);
        } catch (NoSuchFileException exception) {
            LOGGER.error("CSV-файл зі столиками не знайдено: {}", path, exception);
            throw exception;
        } catch (IOException | SecurityException exception) {
            LOGGER.error("Не вдалося прочитати CSV-файл зі столиками: {}", path, exception);
            throw exception;
        } catch (InvalidDataException exception) {
            LOGGER.error("CSV-файл зі столиками має некоректну структуру: {}", path, exception);
            throw exception;
        } finally {
            LOGGER.info("Завершено спробу читання CSV зі столиками: {}", path);
        }
    }

    /** Parses a single CSV row and converts domain validation errors to InvalidDataException. */
    public static RestaurantTable parseRow(String rawLine, int lineNumber)
            throws InvalidDataException {
        if (rawLine == null) {
            throw new InvalidDataException("Рядок " + lineNumber + ": значення рядка відсутнє");
        }
        String[] columns = rawLine.split(",", -1);
        if (columns.length != 3) {
            throw new InvalidDataException("Рядок " + lineNumber
                    + ": очікується 3 колонки (tableNumber,capacity,zone), отримано "
                    + columns.length);
        }

        try {
            int tableNumber = Integer.parseInt(columns[0].strip());
            int capacity = Integer.parseInt(columns[1].strip());
            TableZone zone = TableZone.valueOf(columns[2].strip().toUpperCase(Locale.ROOT));
            return new RestaurantTable(tableNumber, capacity, zone);
        } catch (IllegalArgumentException exception) {
            throw new InvalidDataException(
                    "Рядок " + lineNumber + ": некоректні дані столика — "
                            + exception.getMessage(), exception);
        }
    }
}
