package ua.restaurant.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RestaurantTable(
        @Min(value = 1, message = "Номер столика має бути не меншим за 1")
        @Max(value = 200, message = "Номер столика не може перевищувати 200")
        int tableNumber,
        @Positive(message = "Місткість столика має бути додатною")
        @Max(value = 20, message = "Місткість столика не може перевищувати 20")
        int capacity,
        @NotNull(message = "Необхідно вказати зону ресторану")
        TableZone zone) implements Comparable<RestaurantTable> {

    public String identity() {
        return Integer.toString(tableNumber);
    }

    @Override
    public int compareTo(RestaurantTable other) {
        int byNumber = Integer.compare(tableNumber, other.tableNumber);
        if (byNumber != 0) {
            return byNumber;
        }
        int byCapacity = Integer.compare(capacity, other.capacity);
        return byCapacity != 0 ? byCapacity : zone.compareTo(other.zone);
    }
}
