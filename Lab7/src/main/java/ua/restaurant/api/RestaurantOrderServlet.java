package ua.restaurant.api;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.repository.DuplicateIdentityException;
import ua.restaurant.repository.RestaurantOrderRepository;
import ua.restaurant.repository.SortOrder;

public final class RestaurantOrderServlet extends HttpServlet {
    private final RestaurantOrderRepository repository;
    private final JsonSupport json;
    private final Map<String, Comparator<RestaurantOrder>> comparators = Map.of(
            "id", Comparator.comparing(RestaurantOrder::getOrderId),
            "amount", Comparator.comparingDouble(RestaurantOrder::getTotalAmount),
            "date", Comparator.comparing(order -> order.getReservation().getReservationDate()));

    public RestaurantOrderServlet(RestaurantOrderRepository repository, JsonSupport json) {
        this.repository = repository;
        this.json = json;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo();
        if ("/stats".equals(path)) {
            ApiSupport.validateNoQueryParams(request);
            json.write(response, 200, Map.of(
                    "count", repository.size(),
                    "byDate", repository.countByReservationDate(),
                    "amount", repository.totalAmountStatistics()));
            return;
        }

        String identity = ApiSupport.identity(request);
        if (identity != null) {
            ApiSupport.validateNoQueryParams(request);
            RestaurantOrder order = repository.findByIdentity(identity)
                    .orElseThrow(() -> new ApiException(404, "Not Found", "Замовлення не знайдено"));
            json.write(response, 200, order);
            return;
        }

        if (!isCollection(request)) {
            throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        }

        ApiSupport.validateParams(request,
                "sort", "order", "limit", "offset", "q", "minAmount", "maxAmount");

        String sort = request.getParameter("sort");
        Comparator<RestaurantOrder> comparator = comparators.get(sort == null ? "id" : sort);
        if (comparator == null) {
            throw new ApiException(400, "Bad Request", "Невідоме поле сортування");
        }

        SortOrder direction = ApiSupport.sortOrder(request);
        if (direction == SortOrder.DESC) {
            comparator = comparator.reversed();
        }

        int limit = ApiSupport.integer(request, "limit", 100, 1, 500);
        int offset = ApiSupport.integer(request, "offset", 0, 0, Integer.MAX_VALUE);
        double minimumAmount = ApiSupport.decimal(request, "minAmount", 0.0);
        double maximumAmount = ApiSupport.decimal(request, "maxAmount", Double.MAX_VALUE);
        if (minimumAmount > maximumAmount) {
            throw new ApiException(400, "Bad Request", "Мінімальна сума більша за максимальну");
        }

        String query = request.getParameter("q");
        // Reuse the Lab 5 search methods before applying the selected sort and pagination.
        Set<String> matchingIds = query == null ? null
                : repository.findByOrderIdPart(query, Integer.MAX_VALUE).stream()
                        .map(RestaurantOrder::getOrderId)
                        .collect(Collectors.toSet());
        Set<String> matchingAmountIds = repository
                .findByTotalAmountRange(minimumAmount, maximumAmount, Integer.MAX_VALUE).stream()
                .map(RestaurantOrder::getOrderId)
                .collect(Collectors.toSet());

        List<RestaurantOrder> result = repository.findAllSorted(comparator).stream()
                .filter(order -> matchingIds == null || matchingIds.contains(order.getOrderId()))
                .filter(order -> matchingAmountIds.contains(order.getOrderId()))
                .skip(offset)
                .limit(limit)
                .toList();

        json.write(response, 200, result);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ApiSupport.validateNoQueryParams(request);
        if ("/stats".equals(request.getPathInfo())) {
            throw new ApiException(405, "Method Not Allowed", "Метод не підтримується для цього маршруту");
        }
        if (!isCollection(request)) {
            throw new ApiException(405, "Method Not Allowed", "POST дозволено лише для колекції замовлень");
        }

        RestaurantOrder order = json.readValid(request, RestaurantOrder.class);
        if (!repository.addIfAbsent(order)) {
            throw new DuplicateIdentityException(order.getOrderId(), RestaurantOrder.class);
        }

        response.setHeader("Location", request.getRequestURL() + "/"
                + ApiSupport.encodePathSegment(order.getOrderId()));
        json.write(response, 201, order);
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ApiSupport.validateNoQueryParams(request);
        if ("/stats".equals(request.getPathInfo())) {
            throw new ApiException(405, "Method Not Allowed", "Метод не підтримується для цього маршруту");
        }

        String identity = ApiSupport.identity(request);
        if (identity == null) {
            throw new ApiException(405, "Method Not Allowed", "PUT дозволено лише для конкретного замовлення");
        }

        RestaurantOrder order = json.readValid(request, RestaurantOrder.class);
        if (!order.getOrderId().equals(identity)) {
            throw new ApiException(400, "Bad Request", "Ідентифікатор у тілі не збігається з URL");
        }
        if (!repository.replace(order)) {
            throw new ApiException(404, "Not Found", "Замовлення не знайдено");
        }
        json.write(response, 200, order);
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) {
        ApiSupport.validateNoQueryParams(request);
        if ("/stats".equals(request.getPathInfo())) {
            throw new ApiException(405, "Method Not Allowed", "Метод не підтримується для цього маршруту");
        }

        String identity = ApiSupport.identity(request);
        if (identity == null) {
            throw new ApiException(405, "Method Not Allowed", "DELETE дозволено лише для конкретного замовлення");
        }
        if (!repository.removeByIdentity(identity)) {
            throw new ApiException(404, "Not Found", "Замовлення не знайдено");
        }
        response.setStatus(204);
    }

    private static boolean isCollection(HttpServletRequest request) {
        String path = request.getPathInfo();
        return path == null || path.isEmpty() || "/".equals(path);
    }

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ApiSupport.validateResourcePath(request);
        if (!List.of("GET", "POST", "PUT", "DELETE").contains(request.getMethod())) {
            throw new ApiException(405, "Method Not Allowed", "Метод не підтримується");
        }
        super.service(request, response);
    }
}
