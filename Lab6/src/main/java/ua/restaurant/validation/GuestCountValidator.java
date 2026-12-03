package ua.restaurant.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.restaurant.model.Reservation;

public class GuestCountValidator implements ConstraintValidator<ValidGuestCount, Reservation> {
    @Override
    public boolean isValid(Reservation value, ConstraintValidatorContext context) {
        if (value == null || value.getTable() == null) {
            return true;
        }
        if (value.getGuestCount() <= value.getTable().capacity()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("guestCount")
                .addConstraintViolation();
        return false;
    }
}
