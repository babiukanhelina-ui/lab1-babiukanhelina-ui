package ua.restaurant.api;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Handles unknown paths inside the API namespace so they use the standard ApiError format.
 */
public final class ApiNotFoundServlet extends HttpServlet {
    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) {
        throw new ApiException(404, "Not Found", "Маршрут API не знайдено");
    }
}
