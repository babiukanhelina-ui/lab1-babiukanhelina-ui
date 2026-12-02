package ua.restaurant.model;

import ua.restaurant.util.RestaurantUtils;

/**
 * Immutable restaurant customer.
 *
 * @param phone normalized customer phone number
 * @param name normalized customer name
 * @param email normalized customer email address
 */
public record Customer(String phone, String name, String email) {

    public Customer {
        phone = RestaurantUtils.validatePhone(phone);
        name = RestaurantUtils.capitalizeName(name);
        email = RestaurantUtils.validateEmail(email);
    }
}
