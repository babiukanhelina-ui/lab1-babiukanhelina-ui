package ua.restaurant.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class JsonSupport {
    private final ObjectMapper mapper;
    private final Validator validator;

    public JsonSupport(Validator validator) {
        this.validator = validator;
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    public <T> T readValid(HttpServletRequest request, Class<T> type) throws IOException {
        if (request.getContentType() == null ||
                !request.getContentType().toLowerCase(java.util.Locale.ROOT).startsWith("application/json")) {
            throw new ApiException(415, "Unsupported Media Type", "Потрібно передати дані у форматі application/json");
        }
        T value;
        try {
            value = mapper.readValue(request.getInputStream(), type);
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new ApiException(400, "Bad Request", "Некоректний JSON або структура даних");
        }
        Set<ConstraintViolation<T>> violations = validator.validate(value);
        if (!violations.isEmpty()) {
            List<String> messages = violations.stream()
                    .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage()).toList();
            throw new ValidationApiException(messages);
        }
        return value;
    }

    public void write(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        mapper.writeValue(response.getOutputStream(), body);
    }

    public String toJson(Object body) throws JsonProcessingException {
        return mapper.writeValueAsString(body);
    }
}
