package ua.restaurant.util;

import ua.restaurant.model.Reservation;
import ua.restaurant.model.ReservationStatus;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.model.TableZone;

import java.time.Duration;
import java.util.Arrays;
import java.util.regex.Pattern;

/** Public API for restaurant-domain validation, normalization and calculations. */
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

    /** The domain profile requires a non-blank phone; presentation separators are normalized. */
    public static String validatePhone(String value) {
        String phone = FormatHelper.normalizePhone(
                ValidationHelper.requireNotBlank(value, "Phone"));
        return ValidationHelper.requireNotBlank(phone, "Phone after normalization");
    }

    public static String capitalizeName(String value) {
        return FormatHelper.capitalizeWords(
                ValidationHelper.requireNotBlank(value, "Name"));
    }

    /** The domain profile requires a non-blank email containing the @ character. */
    public static String validateEmail(String value) {
        String email = FormatHelper.normalizeEmail(
                ValidationHelper.requireNotBlank(value, "Email"));
        if (!EMAIL_AT_PATTERN.matcher(email).find()) {
            throw new IllegalArgumentException(
                    "Email expected non-blank text containing '@', got: '"
                            + value + "'");
        }
        return email;
    }

    /** Returns a user-facing description for every table zone. */
    public static String zoneDescription(TableZone zone) {
        TableZone checked = ValidationHelper.requireNotNull(zone, "Table zone");
        return switch (checked) {
            case MAIN_HALL -> "Головна зала ресторану";
            case TERRACE -> "Відкрита тераса";
            case VIP -> "Окрема VIP-зона";
            case BAR -> "Місця біля бару";
        };
    }

    /** Returns the action available for the current reservation status. */
    public static String availableAction(ReservationStatus status) {
        ReservationStatus checked =
                ValidationHelper.requireNotNull(status, "Reservation status");
        return switch (checked) {
            case PENDING -> "Підтвердити або скасувати бронювання";
            case CONFIRMED -> "Посадити гостей або скасувати бронювання";
            case SEATED -> "Завершити обслуговування";
            case COMPLETED, CANCELLED -> "Подальші дії недоступні";
        };
    }

    /** Formats an amount using two decimal places. */
    public static String formatMoney(double amount) {
        ValidationHelper.requireFinite(amount, "Amount");
        return FormatHelper.formatMoney(amount);
    }

    /** Calculates the reservation duration in whole minutes. */
    public static long durationMinutes(Reservation reservation) {
        Reservation checked = ValidationHelper.requireNotNull(reservation, "Reservation");
        return Duration.between(checked.getStartTime(), checked.getEndTime()).toMinutes();
    }

    /** Calculates the order amount after the discount has been applied. */
    public static double finalAmount(RestaurantOrder order) {
        RestaurantOrder checked = ValidationHelper.requireNotNull(order, "Restaurant order");
        return checked.getTotalAmount() - checked.getDiscountAmount();
    }

    /**
     * Demonstrates package-private access inside this package.
     * Main can call this public facade but cannot access the helpers directly.
     */
    public static String packagePrivateAccessDemonstration() {
        String checked = ValidationHelper.requireNotBlank("  package scope  ", "Demo value");
        String normalized = FormatHelper.normalizeUpper(checked);
        return "ValidationHelper + FormatHelper + TableZone -> " + normalized
                + "; допустимі зони=" + Arrays.toString(TableZone.values());
    }
}
