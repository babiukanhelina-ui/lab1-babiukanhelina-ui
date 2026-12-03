package ua.restaurant.io;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Properties;
import org.junit.jupiter.api.Test;

class AppPropertiesTest {
    @Test
    void readsConfiguredPortIncludingZero() {
        Properties values = new Properties();
        values.setProperty("server.port", "0");
        assertEquals(0, new AppProperties(values).port("server.port"));
    }

    @Test
    void rejectsMissingPort() {
        assertThrows(IllegalArgumentException.class,
                () -> new AppProperties(new Properties()).port("server.port"));
    }

    @Test
    void rejectsPortOutsideValidRange() {
        Properties values = new Properties();
        values.setProperty("server.port", "65536");
        assertThrows(IllegalArgumentException.class,
                () -> new AppProperties(values).port("server.port"));
    }
}
