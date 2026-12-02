package ua.restaurant.model;

import ua.restaurant.util.RestaurantUtils;

/** Immutable restaurant customer represented by a record. */
public record Customer(String phone, String name, String email) {

    public Customer {
        phone = RestaurantUtils.validatePhone(phone);
        name = RestaurantUtils.capitalizeName(name);
        email = RestaurantUtils.validateEmail(email);
    }
}
