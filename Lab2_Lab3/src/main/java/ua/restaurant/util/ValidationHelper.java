package ua.restaurant.util;

/** Package-private validation helpers shared by classes in this package. */
final class ValidationHelper {

    private ValidationHelper() {
        // Utility class.
    }

    static <T> T requireNotNull(T value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " не може бути null");
        }
        return value;
    }

    static String requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " не може бути порожнім");
        }
        return value.trim();
    }

    static int requireInRange(int value, int min, int max, String fieldName) {
        if (min > max) {
            throw new IllegalArgumentException("Некоректний діапазон для поля " + fieldName);
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException(
                    fieldName + " має бути в діапазоні [" + min + ", " + max + "], отримано: " + value);
        }
        return value;
    }

    static double requireInRange(double value, double min, double max, String fieldName) {
        requireFinite(value, fieldName);
        requireFinite(min, "Мінімальна межа");
        requireFinite(max, "Максимальна межа");
        if (min > max) {
            throw new IllegalArgumentException("Некоректний діапазон для поля " + fieldName);
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException(
                    fieldName + " має бути в діапазоні [" + min + ", " + max + "], отримано: " + value);
        }
        return value;
    }

    static double requireNonNegative(double value, String fieldName) {
        requireFinite(value, fieldName);
        if (value < 0.0) {
            throw new IllegalArgumentException(fieldName + " не може бути від'ємним: " + value);
        }
        return value;
    }

    static double requireFinite(double value, String fieldName) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(fieldName + " має бути скінченним числом: " + value);
        }
        return value;
    }
}
