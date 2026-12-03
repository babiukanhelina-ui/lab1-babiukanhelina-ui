package ua.restaurant.api;

import jakarta.servlet.http.HttpServletRequest;
import ua.restaurant.repository.SortOrder;

final class ApiSupport {
    private ApiSupport() {
    }

    static String identity(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.isEmpty() || "/".equals(path)) {
            return null;
        }
        if (!path.startsWith("/") || path.substring(1).contains("/")) {
            return null;
        }
        return java.net.URLDecoder.decode(
                path.substring(1).replace("+", "%2B"),
                java.nio.charset.StandardCharsets.UTF_8);
    }

    static String encodePathSegment(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
    }

    static String location(HttpServletRequest request, String identity) {
        String base = request.getRequestURL().toString();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + encodePathSegment(identity);
    }

    static void validateResourcePath(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.isEmpty() || "/".equals(path) || "/stats".equals(path)) {
            return;
        }
        if (!path.startsWith("/") || path.substring(1).isBlank() || path.substring(1).contains("/")) {
            throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        }
    }

    static void validateNoQueryParams(HttpServletRequest request) {
        String query = request.getQueryString();
        if (query != null && !query.isBlank()) {
            throw new ApiException(400, "Bad Request", "Цей маршрут не приймає параметрів запиту");
        }
    }

    static int integer(HttpServletRequest request, String key, int fallback, int minimum, int maximum) {
        String raw = request.getParameter(key);
        if (raw == null) {
            return fallback;
        }
        try {
            int value = Integer.parseInt(raw);
            if (value < minimum || value > maximum) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new ApiException(400, "Bad Request", "Некоректний параметр " + key);
        }
    }

    static double decimal(HttpServletRequest request, String key, double fallback) {
        String raw = request.getParameter(key);
        if (raw == null) {
            return fallback;
        }
        try {
            double value = Double.parseDouble(raw);
            if (!Double.isFinite(value) || value < 0.0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new ApiException(400, "Bad Request", "Некоректний параметр " + key);
        }
    }

    static void validateParams(HttpServletRequest request, String... allowed) {
        java.util.Set<String> allowedNames = java.util.Set.of(allowed);
        for (String name : request.getParameterMap().keySet()) {
            if (!allowedNames.contains(name)) {
                throw new ApiException(400, "Bad Request", "Невідомий параметр: " + name);
            }
        }
    }

    static SortOrder sortOrder(HttpServletRequest request) {
        String value = request.getParameter("order");
        if (value == null) {
            return SortOrder.ASC;
        }
        try {
            return SortOrder.valueOf(value.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ApiException(400, "Bad Request", "Параметр order має бути ASC або DESC");
        }
    }
}
