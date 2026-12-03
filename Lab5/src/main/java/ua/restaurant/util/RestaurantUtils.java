package ua.restaurant.util;

import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.TableZone;

import java.time.Duration;
import java.util.Arrays;
import java.util.regex.Pattern;

/** Public facade for validation, normalization, calculations and switch expressions. */
public final class RestaurantUtils {

    private static final Pattern EMAIL_AT_PATTERN = Pattern.compile("@");

    private RestaurantUtils() {
        // Utility class.
    }

    public static <T> T requireNotNull(T value, String fieldName) {
        return ValidationHelper.requireNotNull(value, fieldName);
    }

    public static String requireNotBlank(String value, String fieldName) {
        return ValidationHelper.requireNotBlank(value, fieldName);
    }

    public static int requireInRange(int value, int min, int max, String fieldName) {
        return ValidationHelper.requireInRange(value, min, max, fieldName);
    }

    public static double requireInRange(double value, double min, double max, String fieldName) {
        return ValidationHelper.requireInRange(value, min, max, fieldName);
    }

    public static double requireNonNegative(double value, String fieldName) {
        return ValidationHelper.requireNonNegative(value, fieldName);
    }

    public static String normalize(String value, String fieldName) {
        return FormatHelper.normalizeText(ValidationHelper.requireNotBlank(value, fieldName));
    }

    public static String normalizeUpper(String value, String fieldName) {
        return FormatHelper.normalizeUpper(ValidationHelper.requireNotBlank(value, fieldName));
    }

    public static String normalizeEmail(String value, String fieldName) {
        return FormatHelper.normalizeEmail(ValidationHelper.requireNotBlank(value, fieldName));
    }

    /** The variant profile requires a non-empty phone; separators are normalized. */
    public static String validatePhone(String value) {
        String phone = FormatHelper.normalizePhone(
                ValidationHelper.requireNotBlank(value, "Телефон"));
        return ValidationHelper.requireNotBlank(phone, "Телефон після нормалізації");
    }

    public static String capitalizeName(String value) {
        return FormatHelper.capitalizeWords(
                ValidationHelper.requireNotBlank(value, "Ім'я"));
    }

    /** The variant profile requires a non-empty email containing '@'. */
    public static String validateEmail(String value) {
        String email = FormatHelper.normalizeEmail(
                ValidationHelper.requireNotBlank(value, "Email"));
        if (!EMAIL_AT_PATTERN.matcher(email).find()) {
            throw new IllegalArgumentException(
                    "Email має містити символ '@', отримано: '" + value + "'");
        }
        return email;
    }

    /** Exhaustive switch expression for all restaurant zones (no default branch). */
    public static String zoneDescription(TableZone zone) {
        TableZone checked = ValidationHelper.requireNotNull(zone, "Зона столика");
        return switch (checked) {
            case MAIN_HALL -> "Головна зала ресторану";
            case TERRACE -> "Відкрита тераса";
            case VIP -> "Окрема VIP-зона";
            case BAR -> "Місця біля бару";
        };
    }

    /** Exhaustive switch expression for all reservation statuses. */
    public static String availableAction(ReservationStatus status) {
        ReservationStatus checked =
                ValidationHelper.requireNotNull(status, "Статус бронювання");
        return switch (checked) {
            case PENDING -> "Підтвердити або скасувати бронювання";
            case CONFIRMED -> "Посадити гостей або скасувати бронювання";
            case SEATED -> "Завершити обслуговування";
            case COMPLETED, CANCELLED -> "Подальші дії недоступні";
        };
    }

    public static String formatMoney(double amount) {
        ValidationHelper.requireFinite(amount, "Сума");
        return FormatHelper.formatMoney(amount);
    }

    public static long durationMinutes(Reservation reservation) {
        Reservation checked = ValidationHelper.requireNotNull(reservation, "Бронювання");
        return Duration.between(checked.getStartTime(), checked.getEndTime()).toMinutes();
    }

    public static double finalAmount(RestaurantOrder order) {
        RestaurantOrder checked = ValidationHelper.requireNotNull(order, "Замовлення");
        return checked.getTotalAmount() - checked.getDiscountAmount();
    }

    /** Demonstrates package-private access through a public method in the same package. */
    public static String packagePrivateAccessDemonstration() {
        String checked = ValidationHelper.requireNotBlank("  package scope  ", "Демонстраційне значення");
        String normalized = FormatHelper.normalizeUpper(checked);
        return "ValidationHelper + FormatHelper -> " + normalized
                + "; доступні зони=" + Arrays.toString(TableZone.values());
    }
}
