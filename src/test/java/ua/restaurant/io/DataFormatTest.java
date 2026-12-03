package ua.restaurant.io;

import org.junit.jupiter.api.Test;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DataFormatTest {
    @Test
    void jsonExtensionIsDetected() {
        assertEquals(DataFormat.JSON, DataFormat.fromPath(Path.of("items.json")));
    }
}
