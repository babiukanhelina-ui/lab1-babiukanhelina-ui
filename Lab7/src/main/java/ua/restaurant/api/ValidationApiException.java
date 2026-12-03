package ua.restaurant.api;

import java.util.List;

public final class ValidationApiException extends ApiException {
    private final List<String> violations;
    public ValidationApiException(List<String> violations) {
        super(400, "Bad Request", "Дані не пройшли перевірку");
        this.violations = List.copyOf(violations);
    }
    public List<String> violations() { return violations; }
}
