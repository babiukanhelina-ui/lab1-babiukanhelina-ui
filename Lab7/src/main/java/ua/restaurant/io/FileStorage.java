package ua.restaurant.io;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class FileStorage<T> {
    private final Class<T> type;
    private final ObjectMapper json;
    private final ObjectMapper yaml;

    public FileStorage(Class<T> type) {
        this.type = type;
        this.json = mapper(new ObjectMapper());
        this.yaml = mapper(new ObjectMapper(new YAMLFactory()));
    }

    private ObjectMapper mapper(ObjectMapper mapper) {
        return mapper.registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public List<T> load(Path path) throws IOException {
        ObjectMapper mapper = mapperFor(path);
        return mapper.readerForListOf(type).readValue(path.toFile());
    }

    public void save(Path path, List<T> values) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        mapperFor(path).writerWithDefaultPrettyPrinter().writeValue(path.toFile(), values);
    }

    private ObjectMapper mapperFor(Path path) {
        return switch (DataFormat.fromPath(path)) {
            case JSON -> json;
            case YAML -> yaml;
        };
    }
}
