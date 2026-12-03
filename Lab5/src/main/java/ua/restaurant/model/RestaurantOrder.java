package ua.restaurant.model;

import ua.restaurant.util.RestaurantUtils;

import java.util.Objects;

/** Mutable order because its discount amount can change. */
public class RestaurantOrder implements Comparable<RestaurantOrder> {

    private final String orderId;
    private final Reservation reservation;
    private final double totalAmount;
    private double discountAmount;

    public RestaurantOrder(String orderId, Reservation reservation,
                           double totalAmount, double discountAmount) {
        this.orderId = RestaurantUtils.requireNotBlank(orderId, "Номер замовлення");
        this.reservation = RestaurantUtils.requireNotNull(reservation, "Бронювання");
        this.totalAmount = RestaurantUtils.requireNonNegative(totalAmount, "Сума замовлення");
        setDiscountAmount(discountAmount);
    }

    public String getOrderId() {
        return orderId;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public final void setDiscountAmount(double discountAmount) {
        this.discountAmount = RestaurantUtils.requireInRange(
                discountAmount, 0.0, totalAmount, "Знижка");
    }

    /** The externally assigned order ID defines the order identity. */
    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (object == null || getClass() != object.getClass()) {
            return false;
        }
        RestaurantOrder that = (RestaurantOrder) object;
        return orderId.equals(that.orderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(orderId);
    }

    @Override
    public String toString() {
        return "RestaurantOrder{" +
                "orderId='" + orderId + '\'' +
                ", reservationDate=" + reservation.getReservationDate() +
                ", tableNumber=" + reservation.getTable().tableNumber() +
                ", totalAmount=" + RestaurantUtils.formatMoney(totalAmount) +
                ", discountAmount=" + RestaurantUtils.formatMoney(discountAmount) +
                '}';
    }

    /**
     * Compares orders by their stable order identifier.
     *
     * @param other order to compare with
     * @return the result of comparing the order identifiers
     */
    @Override
    public int compareTo(RestaurantOrder other) {
        Objects.requireNonNull(other, "other must not be null");
        return orderId.compareTo(other.orderId);
    }

}
