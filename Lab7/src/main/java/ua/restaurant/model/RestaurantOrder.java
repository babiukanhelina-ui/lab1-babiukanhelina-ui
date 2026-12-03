package ua.restaurant.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.Objects;
import ua.restaurant.validation.ValidDiscount;

@ValidDiscount
public class RestaurantOrder implements Comparable<RestaurantOrder> {
    @NotBlank(message = "Номер замовлення не може бути порожнім")
    @Size(min = 4, max = 20, message = "Номер замовлення має містити від 4 до 20 символів")
    @Pattern(regexp = "[A-Z0-9-]+", message = "Номер замовлення може містити лише великі латинські літери, цифри та дефіс")
    private final String orderId;

    @Valid
    @NotNull(message = "Необхідно вказати бронювання")
    private final Reservation reservation;

    @Positive(message = "Сума замовлення має бути більшою за нуль")
    private final double totalAmount;

    @PositiveOrZero(message = "Знижка не може бути від'ємною")
    private final double discountAmount;

    @JsonCreator
    public RestaurantOrder(
            @JsonProperty("orderId") String orderId,
            @JsonProperty("reservation") Reservation reservation,
            @JsonProperty("totalAmount") double totalAmount,
            @JsonProperty("discountAmount") double discountAmount) {
        this.orderId = orderId;
        this.reservation = reservation;
        this.totalAmount = totalAmount;
        this.discountAmount = discountAmount;
    }

    public String getOrderId() { return orderId; }
    public Reservation getReservation() { return reservation; }
    public double getTotalAmount() { return totalAmount; }
    public double getDiscountAmount() { return discountAmount; }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (object == null || getClass() != object.getClass()) return false;
        RestaurantOrder that = (RestaurantOrder) object;
        return Objects.equals(orderId, that.orderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(orderId);
    }

    @Override
    public int compareTo(RestaurantOrder other) {
        return orderId.compareTo(other.orderId);
    }
}
