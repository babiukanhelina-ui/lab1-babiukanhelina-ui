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
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.repository.DuplicateIdentityException;
import ua.restaurant.repository.RestaurantTableRepository;
import ua.restaurant.repository.SortOrder;

public final class RestaurantTableServlet extends HttpServlet {
    private final RestaurantTableRepository repository;
    private final JsonSupport json;
    private final Map<String, Comparator<RestaurantTable>> comparators = Map.of(
            "number", Comparator.comparingInt(RestaurantTable::tableNumber),
            "capacity", Comparator.comparingInt(RestaurantTable::capacity),
            "zone", Comparator.comparing(table -> table.zone().name()));

    public RestaurantTableServlet(RestaurantTableRepository repository, JsonSupport json) {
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
                    "byZone", repository.countByZone(),
                    "capacity", repository.capacityStatistics()));
            return;
        }

        String identity = ApiSupport.identity(request);
        if (identity != null) {
            ApiSupport.validateNoQueryParams(request);
            RestaurantTable table = repository.findByIdentity(identity)
                    .orElseThrow(() -> new ApiException(404, "Not Found", "Столик не знайдено"));
            json.write(response, 200, table);
            return;
        }

        if (!isCollection(request)) {
            throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        }

        ApiSupport.validateParams(request,
                "sort", "order", "limit", "offset", "zone", "minCapacity", "maxCapacity", "q");

        String sort = request.getParameter("sort");
        Comparator<RestaurantTable> comparator = comparators.get(sort == null ? "number" : sort);
        if (comparator == null) {
            throw new ApiException(400, "Bad Request", "Невідоме поле сортування");
        }

        SortOrder direction = ApiSupport.sortOrder(request);
        if (direction == SortOrder.DESC) {
            comparator = comparator.reversed();
        }

        int limit = ApiSupport.integer(request, "limit", 100, 1, 500);
        int offset = ApiSupport.integer(request, "offset", 0, 0, Integer.MAX_VALUE);
        int minimumCapacity = ApiSupport.integer(request, "minCapacity", 1, 1, 20);
        int maximumCapacity = ApiSupport.integer(request, "maxCapacity", 20, 1, 20);
        if (minimumCapacity > maximumCapacity) {
            throw new ApiException(400, "Bad Request", "Мінімальна місткість більша за максимальну");
        }

        String zone = request.getParameter("zone");
        String query = request.getParameter("q");
        if (query != null && query.isBlank()) {
            throw new ApiException(400, "Bad Request", "Параметр q не може бути порожнім");
        }

        // Reuse the domain search methods from Lab 5, then apply the requested order and page.
        Set<Integer> matchingZoneNumbers = zone == null ? null
                : repository.findByZoneName(zone, Integer.MAX_VALUE).stream()
                        .map(RestaurantTable::tableNumber)
                        .collect(Collectors.toSet());
        Set<Integer> matchingCapacityNumbers = repository
                .findByCapacityRange(minimumCapacity, maximumCapacity, Integer.MAX_VALUE).stream()
                .map(RestaurantTable::tableNumber)
                .collect(Collectors.toSet());

        List<RestaurantTable> result = repository.findAllSorted(comparator).stream()
                .filter(table -> matchingZoneNumbers == null
                        || matchingZoneNumbers.contains(table.tableNumber()))
                .filter(table -> matchingCapacityNumbers.contains(table.tableNumber()))
                .filter(table -> query == null || Integer.toString(table.tableNumber()).contains(query))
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
            throw new ApiException(405, "Method Not Allowed", "POST дозволено лише для колекції столиків");
        }

        RestaurantTable table = json.readValid(request, RestaurantTable.class);
        if (!repository.addIfAbsent(table)) {
            throw new DuplicateIdentityException(table.identity(), RestaurantTable.class);
        }

        response.setHeader("Location", ApiSupport.location(request, repository.identityOf(table)));
        json.write(response, 201, table);
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ApiSupport.validateNoQueryParams(request);
        if ("/stats".equals(request.getPathInfo())) {
            throw new ApiException(405, "Method Not Allowed", "Метод не підтримується для цього маршруту");
        }

        String identity = ApiSupport.identity(request);
        if (identity == null) {
            throw new ApiException(405, "Method Not Allowed", "PUT дозволено лише для конкретного столика");
        }

        RestaurantTable table = json.readValid(request, RestaurantTable.class);
        if (!table.identity().equals(identity)) {
            throw new ApiException(400, "Bad Request", "Ідентифікатор у тілі не збігається з URL");
        }
        if (!repository.replace(table)) {
            throw new ApiException(404, "Not Found", "Столик не знайдено");
        }
        json.write(response, 200, table);
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) {
        ApiSupport.validateNoQueryParams(request);
        if ("/stats".equals(request.getPathInfo())) {
            throw new ApiException(405, "Method Not Allowed", "Метод не підтримується для цього маршруту");
        }

        String identity = ApiSupport.identity(request);
        if (identity == null) {
            throw new ApiException(405, "Method Not Allowed", "DELETE дозволено лише для конкретного столика");
        }
        if (!repository.removeByIdentity(identity)) {
            throw new ApiException(404, "Not Found", "Столик не знайдено");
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
