package ua.restaurant.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.restaurant.model.RestaurantOrder;

public class DiscountValidator implements ConstraintValidator<ValidDiscount, RestaurantOrder> {
    @Override
    public boolean isValid(RestaurantOrder value, ConstraintValidatorContext context) {
        if (value == null || value.getDiscountAmount() <= value.getTotalAmount()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("discountAmount")
                .addConstraintViolation();
        return false;
    }
}
