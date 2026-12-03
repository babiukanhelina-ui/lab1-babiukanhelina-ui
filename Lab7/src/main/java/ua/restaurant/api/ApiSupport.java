package ua.restaurant.api;

import jakarta.servlet.http.HttpServletRequest;

final class ApiSupport {
    private ApiSupport() {}
    static String identity(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.isEmpty() || path.equals("/")) return null;
        if (!path.startsWith("/") || path.substring(1).contains("/")) return null;
        return java.net.URLDecoder.decode(path.substring(1).replace("+", "%2B"), java.nio.charset.StandardCharsets.UTF_8);
    }
    static String encodePathSegment(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
    static int integer(HttpServletRequest request, String key, int fallback, int minimum, int maximum) {
        String raw = request.getParameter(key);
        if (raw == null) return fallback;
        try {
            int value = Integer.parseInt(raw);
            if (value < minimum || value > maximum) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException ex) {
            throw new ApiException(400, "Bad Request", "Некоректний параметр " + key);
        }
    }
    static double decimal(HttpServletRequest request, String key, double fallback) {
        String raw = request.getParameter(key);
        if (raw == null) return fallback;
        try {
            double value = Double.parseDouble(raw);
            if (!Double.isFinite(value) || value < 0) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException ex) {
            throw new ApiException(400, "Bad Request", "Некоректний параметр " + key);
        }
    }
    static void validateParams(HttpServletRequest request, String... allowed) {
        for (String name : request.getParameterMap().keySet()) {
            if (!java.util.Arrays.asList(allowed).contains(name))
                throw new ApiException(400, "Bad Request", "Невідомий параметр: " + name);
        }
    }
    static String order(HttpServletRequest request) {
        String value = request.getParameter("order");
        if (value == null) return "ASC";
        if (!value.equalsIgnoreCase("ASC") && !value.equalsIgnoreCase("DESC"))
            throw new ApiException(400, "Bad Request", "Параметр order має бути ASC або DESC");
        return value.toUpperCase(java.util.Locale.ROOT);
    }
}
