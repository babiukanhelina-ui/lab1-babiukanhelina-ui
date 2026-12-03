package ua.restaurant.model;

import ua.restaurant.util.RestaurantUtils;

/** Immutable restaurant table represented by a record. */
public record RestaurantTable(int tableNumber, int capacity, TableZone zone)
        implements Comparable<RestaurantTable> {

    public RestaurantTable {
        tableNumber = RestaurantUtils.requireInRange(tableNumber, 1, 200, "Номер столика");
        capacity = RestaurantUtils.requireInRange(capacity, 1, 20, "Місткість столика");
        zone = RestaurantUtils.requireNotNull(zone, "Зона столика");
    }

    /**
     * Returns the stable string identity used by the repository.
     *
     * @return the table number as a string
     */
    public String identity() {
        return Integer.toString(tableNumber);
    }

    /**
     * Compares tables by number, capacity, and zone.
     *
     * @param other table to compare with
     * @return a negative, zero, or positive value according to natural order
     */
    @Override
    public int compareTo(RestaurantTable other) {
        java.util.Objects.requireNonNull(other, "other must not be null");
        int byNumber = Integer.compare(tableNumber, other.tableNumber);
        if (byNumber != 0) {
            return byNumber;
        }

        int byCapacity = Integer.compare(capacity, other.capacity);
        if (byCapacity != 0) {
            return byCapacity;
        }
        return zone.compareTo(other.zone);
    }

}
