package ua.restaurant.io;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.repository.DuplicateIdentityException;
import ua.restaurant.repository.GenericRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

public class DataLoader<T> {
    private static final Logger LOGGER = LoggerFactory.getLogger(DataLoader.class);

    private final FileStorage<T> storage;
    private final Validator validator;
    private final GenericRepository<T> repository;
    private final Function<T, String> identity;

    public DataLoader(Class<T> type, Validator validator,
                      GenericRepository<T> repository, Function<T, String> identity) {
        this.storage = new FileStorage<>(type);
        this.validator = Objects.requireNonNull(validator, "validator must not be null");
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.identity = Objects.requireNonNull(identity, "identity must not be null");
    }

    public LoadResult load(Path path) {
        List<RejectedRecord> rejected = new ArrayList<>();
        List<T> records;
        try {
            records = storage.load(path);
            if (records == null) {
                throw new IOException("The data file must contain a list of records.");
            }
        } catch (IOException | RuntimeException exception) {
            rejected.add(new RejectedRecord(0, "file",
                    "Не вдалося прочитати файл: " + exception.getMessage()));
            LOGGER.error("File {}: read=0, added=0, rejected=1", path, exception);
            LOGGER.error("Rejected file {}: {}", path, rejected.get(0).message());
            return new LoadResult(0, 0, rejected);
        }

        int added = 0;
        for (int index = 0; index < records.size(); index++) {
            T item = records.get(index);
            int recordNumber = index + 1;
            if (item == null) {
                rejected.add(new RejectedRecord(recordNumber, "record", "Запис не може бути null"));
                continue;
            }

            Set<ConstraintViolation<T>> violations = validator.validate(item);
            if (!violations.isEmpty()) {
                violations.stream()
                        .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                        .forEach(violation -> rejected.add(new RejectedRecord(
                                recordNumber,
                                violation.getPropertyPath().toString(),
                                violation.getMessage())));
                continue;
            }

            try {
                repository.add(item);
                added++;
            } catch (DuplicateIdentityException exception) {
                rejected.add(new RejectedRecord(recordNumber, "identity",
                        "Дублікат ідентифікатора: " + identity.apply(item)));
            } catch (IllegalArgumentException exception) {
                rejected.add(new RejectedRecord(recordNumber, "identity", exception.getMessage()));
            }
        }

        LOGGER.info("File {}: read={}, added={}, rejected={}",
                path, records.size(), added, rejected.size());
        rejected.forEach(item -> LOGGER.warn("Rejected record {}: {} - {}",
                item.recordNumber(), item.field(), item.message()));
        return new LoadResult(records.size(), added, rejected);
    }
}
