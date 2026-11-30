package ua.restaurant.model;

import ua.restaurant.util.RestaurantUtils;

/**
 * Immutable restaurant table.
 *
 * @param tableNumber unique table number
 * @param capacity maximum number of guests
 * @param zone restaurant zone
 */
public record RestaurantTable(int tableNumber, int capacity, TableZone zone) {

    public RestaurantTable {
        tableNumber = RestaurantUtils.requireInRange(tableNumber, 1, 200, "Table number");
        capacity = RestaurantUtils.requireInRange(capacity, 1, 20, "Table capacity");
        zone = RestaurantUtils.requireNotNull(zone, "Table zone");
    }
}
