package ua.restaurant.api;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;
import ua.restaurant.repository.RestaurantTableRepository;
import java.io.IOException;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class RestaurantTableServlet extends HttpServlet {
    private final RestaurantTableRepository repository;
    private final JsonSupport json;
    private final Map<String, Comparator<RestaurantTable>> comparators = Map.of(
            "number", Comparator.comparingInt(RestaurantTable::tableNumber),
            "capacity", Comparator.comparingInt(RestaurantTable::capacity),
            "zone", Comparator.comparing(t -> t.zone().name()));
    public RestaurantTableServlet(RestaurantTableRepository repository, JsonSupport json) {
        this.repository = repository; this.json = json;
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String id = ApiSupport.identity(req);
        if ("/stats".equals(req.getPathInfo())) {
            json.write(res, 200, Map.of("count", repository.size(), "byZone", repository.countByZone(),
                    "capacity", repository.capacityStatistics()));
            return;
        }
        if (id != null) {
            RestaurantTable item = repository.findByIdentity(id).orElseThrow(
                    () -> new ApiException(404, "Not Found", "Столик не знайдено"));
            json.write(res, 200, item); return;
        }
        if (!isCollection(req)) throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        ApiSupport.validateParams(req, "sort", "order", "limit", "offset", "zone", "minCapacity", "maxCapacity", "q");
        String sort = req.getParameter("sort");
        Comparator<RestaurantTable> comparator = comparators.getOrDefault(sort == null ? "number" : sort, null);
        if (comparator == null) throw new ApiException(400, "Bad Request", "Невідоме поле сортування");
        if (ApiSupport.order(req).equals("DESC")) comparator = comparator.reversed();
        int limit = ApiSupport.integer(req, "limit", 100, 1, 500);
        int offset = ApiSupport.integer(req, "offset", 0, 0, Integer.MAX_VALUE);
        String zone = req.getParameter("zone");
        String q = req.getParameter("q");
        int min = ApiSupport.integer(req, "minCapacity", 0, 0, 20);
        int max = ApiSupport.integer(req, "maxCapacity", 20, 0, 20);
        if (min > max) throw new ApiException(400, "Bad Request", "Мінімальна місткість більша за максимальну");
        List<RestaurantTable> result = repository.findAll().stream()
                .filter(t -> zone == null || t.zone().name().equalsIgnoreCase(zone))
                .filter(t -> q == null || Integer.toString(t.tableNumber()).contains(q))
                .filter(t -> t.capacity() >= min && t.capacity() <= max)
                .sorted(comparator).skip(offset).limit(limit).toList();
        json.write(res, 200, result);
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (!isCollection(req)) throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        RestaurantTable item = json.readValid(req, RestaurantTable.class);
        if (!repository.addIfAbsent(item)) throw new ua.restaurant.repository.DuplicateIdentityException(item.identity(), RestaurantTable.class);
        res.setHeader("Location", req.getRequestURL().toString() + "/" + item.identity());
        json.write(res, 201, item);
    }
    @Override protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String id = ApiSupport.identity(req);
        if (id == null) throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        RestaurantTable item = json.readValid(req, RestaurantTable.class);
        if (!item.identity().equals(id)) throw new ApiException(400, "Bad Request", "Ідентифікатор у тілі не збігається з URL");
        if (!repository.replace(item)) throw new ApiException(404, "Not Found", "Столик не знайдено");
        json.write(res, 200, item);
    }
    @Override protected void doDelete(HttpServletRequest req, HttpServletResponse res) {
        String id = ApiSupport.identity(req);
        if (id == null) throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        if (!repository.removeByIdentity(id)) throw new ApiException(404, "Not Found", "Столик не знайдено");
        res.setStatus(204);
    }
    private static boolean isCollection(HttpServletRequest req) {
        String path = req.getPathInfo();
        return path == null || path.isEmpty() || path.equals("/");
    }
    @Override protected void service(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (!List.of("GET","POST","PUT","DELETE").contains(req.getMethod()))
            throw new ApiException(405, "Method Not Allowed", "Метод не підтримується");
        super.service(req,res);
    }
}
