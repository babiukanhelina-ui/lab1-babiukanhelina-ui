package ua.restaurant.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.model.RestaurantOrder;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Domain repository for restaurant orders.
 */
public class RestaurantOrderRepository extends GenericRepository<RestaurantOrder> {

    private static final Logger LOGGER = LoggerFactory.getLogger(RestaurantOrderRepository.class);

    /**
     * Creates a repository that identifies orders by their immutable order ID.
     */
    public RestaurantOrderRepository() {
        super(RestaurantOrder.class, RestaurantOrder::getOrderId);
    }

    /**
     * Returns orders in their natural order.
     *
     * @return orders ordered by order ID
     */
    public List<RestaurantOrder> sortByNaturalOrder() {
        List<RestaurantOrder> result = findAllSorted(Comparator.naturalOrder());
        LOGGER.info("Sorted restaurant orders by natural order: {} result(s)", result.size());
        return result;
    }

    /**
     * Sorts orders by total amount in ascending order.
     *
     * @return orders ordered by total amount and then order ID
     */
    public List<RestaurantOrder> sortByTotalAmountAscending() {
        Comparator<RestaurantOrder> comparator = (left, right) -> {
            int byAmount = Double.compare(left.getTotalAmount(), right.getTotalAmount());
            return byAmount != 0 ? byAmount : left.getOrderId().compareTo(right.getOrderId());
        };
        List<RestaurantOrder> result = findAllSorted(comparator);
        LOGGER.info("Sorted restaurant orders by total amount ASC: {} result(s)", result.size());
        return result;
    }

    /**
     * Sorts orders by reservation date, descending amount, and order ID.
     *
     * @return orders in the requested multi-level order
     */
    public List<RestaurantOrder> sortByDateThenAmountDescending() {
        Comparator<RestaurantOrder> comparator = Comparator
                .comparing((RestaurantOrder order) -> order.getReservation().getReservationDate())
                .thenComparing(Comparator.comparingDouble(RestaurantOrder::getTotalAmount).reversed())
                .thenComparing(RestaurantOrder::getOrderId);
        List<RestaurantOrder> result = findAllSorted(comparator);
        LOGGER.info("Sorted restaurant orders by reservation date, then amount DESC: {} result(s)",
                result.size());
        return result;
    }

    /**
     * Finds orders whose IDs contain the supplied text.
     *
     * @param idPart text to find in order IDs
     * @param limit maximum number of results
     * @return matching orders in natural order
     */
    public List<RestaurantOrder> findByOrderIdPart(String idPart, int limit) {
        String query = requireText(idPart, "idPart");
        requireLimit(limit);
        List<RestaurantOrder> result = stream()
                .filter(order -> order.getOrderId().toLowerCase(java.util.Locale.ROOT)
                        .contains(query.toLowerCase(java.util.Locale.ROOT)))
                .sorted()
                .distinct()
                .limit(limit)
                .toList();
        logSearch("order ID contains '" + idPart + "'", result.size());
        return result;
    }

    /**
     * Finds orders whose total amount is inside the inclusive range.
     *
     * @param minimumAmount lower inclusive bound
     * @param maximumAmount upper inclusive bound
     * @param limit maximum number of results
     * @return matching orders sorted by amount
     */
    public List<RestaurantOrder> findByTotalAmountRange(
            double minimumAmount, double maximumAmount, int limit) {
        validateAmountRange(minimumAmount, maximumAmount);
        requireLimit(limit);
        List<RestaurantOrder> result = stream()
                .filter(order -> Double.compare(order.getTotalAmount(), minimumAmount) >= 0
                        && Double.compare(order.getTotalAmount(), maximumAmount) <= 0)
                .sorted(Comparator.comparingDouble(RestaurantOrder::getTotalAmount)
                        .thenComparing(RestaurantOrder::getOrderId))
                .distinct()
                .limit(limit)
                .toList();
        logSearch("total amount range [" + minimumAmount + ", " + maximumAmount + "]", result.size());
        return result;
    }

    /**
     * Finds orders satisfying both a minimum total amount and a maximum discount.
     *
     * @param minimumAmount minimum total amount
     * @param maximumDiscount maximum discount
     * @param limit maximum number of results
     * @return orders satisfying both conditions
     */
    public List<RestaurantOrder> findByAmountAndDiscountConditions(
            double minimumAmount, double maximumDiscount, int limit) {
        if (!Double.isFinite(minimumAmount) || !Double.isFinite(maximumDiscount)
                || minimumAmount < 0.0 || maximumDiscount < 0.0) {
            throw new IllegalArgumentException("Amount and discount conditions must be finite and non-negative.");
        }
        requireLimit(limit);
        List<RestaurantOrder> result = stream()
                .filter(order -> Double.compare(order.getTotalAmount(), minimumAmount) >= 0
                        && Double.compare(order.getDiscountAmount(), maximumDiscount) <= 0)
                .sorted(Comparator.comparingDouble(RestaurantOrder::getTotalAmount).reversed()
                        .thenComparing(RestaurantOrder::getOrderId))
                .distinct()
                .limit(limit)
                .toList();
        logSearch("minimum amount " + minimumAmount + " and maximum discount " + maximumDiscount,
                result.size());
        return result;
    }

    /**
     * Finds the first order whose ID contains the supplied text.
     *
     * @param idPart text to find in the order ID
     * @return the first matching order, or an empty optional
     */
    public Optional<RestaurantOrder> findFirstByOrderIdPart(String idPart) {
        String query = requireText(idPart, "idPart").toLowerCase(java.util.Locale.ROOT);
        Optional<RestaurantOrder> result = stream()
                .filter(order -> order.getOrderId().toLowerCase(java.util.Locale.ROOT).contains(query))
                .sorted()
                .findFirst();
        logOptionalSearch("order ID contains '" + idPart + "'", result.isEmpty());
        return result;
    }

    /**
     * Returns distinct reservation dates for orders in the supplied amount range.
     *
     * @param minimumAmount lower inclusive bound
     * @param maximumAmount upper inclusive bound
     * @param limit maximum number of dates
     * @return distinct dates in ascending order
     */
    public List<LocalDate> findDistinctReservationDatesInAmountRange(
            double minimumAmount, double maximumAmount, int limit) {
        validateAmountRange(minimumAmount, maximumAmount);
        requireLimit(limit);
        List<LocalDate> result = stream()
                .filter(order -> Double.compare(order.getTotalAmount(), minimumAmount) >= 0
                        && Double.compare(order.getTotalAmount(), maximumAmount) <= 0)
                .map(order -> order.getReservation().getReservationDate())
                .distinct()
                .sorted()
                .limit(limit)
                .toList();
        logSearch("distinct reservation dates in amount range [" + minimumAmount + ", "
                + maximumAmount + "]", result.size());
        return result;
    }

    /**
     * Groups orders by their reservation date.
     *
     * @return a map from reservation date to its orders
     */
    public Map<LocalDate, List<RestaurantOrder>> groupByReservationDate() {
        Map<LocalDate, List<RestaurantOrder>> result = stream()
                .collect(Collectors.groupingBy(order -> order.getReservation().getReservationDate()));
        LOGGER.info("Grouped restaurant orders by reservation date: {} group(s)", result.size());
        return result;
    }

    /**
     * Counts orders for each reservation date.
     *
     * @return a map from reservation date to order count
     */
    public Map<LocalDate, Long> countByReservationDate() {
        Map<LocalDate, Long> result = stream()
                .collect(Collectors.groupingBy(
                        order -> order.getReservation().getReservationDate(),
                        Collectors.counting()));
        LOGGER.info("Counted restaurant orders by reservation date: {} group(s)", result.size());
        return result;
    }

    /**
     * Calculates the sum of all order amounts.
     *
     * @return zero when the repository is empty
     */
    public double totalAmountSum() {
        double result = stream()
                .mapToDouble(RestaurantOrder::getTotalAmount)
                .sum();
        LOGGER.info("Calculated total order amount for {} item(s)", size());
        return result;
    }

    /**
     * Calculates summary statistics for total order amounts.
     *
     * @return amount statistics, including zero-valued statistics for an empty repository
     */
    public DoubleSummaryStatistics totalAmountStatistics() {
        DoubleSummaryStatistics result = stream()
                .mapToDouble(RestaurantOrder::getTotalAmount)
                .summaryStatistics();
        LOGGER.info("Calculated order amount statistics for {} item(s)", result.getCount());
        return result;
    }

    private static String requireText(String text, String name) {
        Objects.requireNonNull(text, name + " must not be null");
        if (text.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank.");
        }
        return text.trim();
    }

    private static void validateAmountRange(double minimumAmount, double maximumAmount) {
        if (!Double.isFinite(minimumAmount) || !Double.isFinite(maximumAmount)
                || minimumAmount < 0.0 || maximumAmount < minimumAmount) {
            throw new IllegalArgumentException("Amount range must be finite, non-negative, and ordered.");
        }
    }

    private static void requireLimit(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("Limit must be positive.");
        }
    }

    private static void logSearch(String criteria, int count) {
        if (count == 0) {
            LOGGER.warn("Search by {} in RestaurantOrderRepository returned no results", criteria);
        } else {
            LOGGER.info("Search by {} in RestaurantOrderRepository returned {} result(s)",
                    criteria, count);
        }
    }

    private static void logOptionalSearch(String criteria, boolean empty) {
        if (empty) {
            LOGGER.warn("Search for {} in RestaurantOrderRepository returned no result", criteria);
        } else {
            LOGGER.info("Search for {} in RestaurantOrderRepository returned one result", criteria);
        }
    }
}
