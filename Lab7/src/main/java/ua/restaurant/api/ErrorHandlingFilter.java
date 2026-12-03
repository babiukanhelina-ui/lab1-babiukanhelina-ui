package ua.restaurant.api;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.restaurant.repository.DuplicateIdentityException;
import java.io.IOException;
import java.util.List;

public final class ErrorHandlingFilter implements Filter {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandlingFilter.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        try {
            chain.doFilter(request, response);
            if (res.getStatus() == 404 && !res.isCommitted()) {
                new JsonSupportHolder().write(res, 404,
                        new ApiError(404, "Not Found", "Маршрут не знайдено", req.getRequestURI(), List.of()));
            }
        } catch (Throwable ex) {
            int status = 500;
            String title = "Internal Server Error";
            String message = "Внутрішня помилка сервера";
            List<String> violations = List.of();
            if (ex instanceof ValidationApiException validation) {
                status = 400; title = "Bad Request"; message = validation.getMessage();
                violations = validation.violations();
            } else if (ex instanceof ApiException api) {
                status = api.status(); title = api.title(); message = api.getMessage();
            } else if (ex instanceof DuplicateIdentityException) {
                status = 409; title = "Conflict"; message = "Запис із таким ідентифікатором уже існує";
            } else if (ex instanceof IllegalArgumentException) {
                status = 400; title = "Bad Request"; message = "Некоректні параметри запиту";
            } else {
                LOG.error("Unhandled request failure for {} {}", req.getMethod(), req.getRequestURI(), ex);
            }
            if (!res.isCommitted()) {
                res.reset();
                new JsonSupportHolder().write(res, status,
                        new ApiError(status, title, message, req.getRequestURI(), violations));
            }
        }
    }

    private static final class JsonSupportHolder {
        void write(HttpServletResponse response, int status, Object value) throws IOException {
            response.setStatus(status);
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/json; charset=UTF-8");
            new com.fasterxml.jackson.databind.ObjectMapper().writeValue(response.getOutputStream(), value);
        }
    }
}
