package ua.restaurant.model;

import ua.restaurant.util.RestaurantUtils;

/** Immutable restaurant table represented by a record. */
public record RestaurantTable(int tableNumber, int capacity, TableZone zone) {

    public RestaurantTable {
        tableNumber = RestaurantUtils.requireInRange(tableNumber, 1, 200, "Номер столика");
        capacity = RestaurantUtils.requireInRange(capacity, 1, 20, "Місткість столика");
        zone = RestaurantUtils.requireNotNull(zone, "Зона столика");
    }
}
