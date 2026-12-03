package ua.restaurant.api;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.restaurant.model.RestaurantOrder;
import ua.restaurant.repository.RestaurantOrderRepository;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class RestaurantOrderServlet extends HttpServlet {
    private final RestaurantOrderRepository repository;
    private final JsonSupport json;
    private final Map<String, Comparator<RestaurantOrder>> comparators = Map.of(
            "id", Comparator.comparing(RestaurantOrder::getOrderId),
            "amount", Comparator.comparingDouble(RestaurantOrder::getTotalAmount),
            "date", Comparator.comparing(o -> o.getReservation().getReservationDate()));
    public RestaurantOrderServlet(RestaurantOrderRepository repository, JsonSupport json) {
        this.repository = repository; this.json = json;
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String id = ApiSupport.identity(req);
        if ("/stats".equals(req.getPathInfo())) {
            json.write(res, 200, Map.of("count", repository.size(), "byDate", repository.countByReservationDate(),
                    "amount", repository.totalAmountStatistics()));
            return;
        }
        if (id != null) {
            RestaurantOrder item = repository.findByIdentity(id).orElseThrow(
                    () -> new ApiException(404, "Not Found", "Замовлення не знайдено"));
            json.write(res, 200, item); return;
        }
        if (!isCollection(req)) throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        ApiSupport.validateParams(req, "sort", "order", "limit", "offset", "q", "minAmount", "maxAmount");
        String sort = req.getParameter("sort");
        Comparator<RestaurantOrder> comparator = comparators.getOrDefault(sort == null ? "id" : sort, null);
        if (comparator == null) throw new ApiException(400, "Bad Request", "Невідоме поле сортування");
        if (ApiSupport.order(req).equals("DESC")) comparator = comparator.reversed();
        int limit = ApiSupport.integer(req, "limit", 100, 1, 500);
        int offset = ApiSupport.integer(req, "offset", 0, 0, Integer.MAX_VALUE);
        String q = req.getParameter("q");
        double min = ApiSupport.decimal(req, "minAmount", 0);
        double max = ApiSupport.decimal(req, "maxAmount", Double.MAX_VALUE);
        if (min > max) throw new ApiException(400, "Bad Request", "Мінімальна сума більша за максимальну");
        List<RestaurantOrder> result = repository.findAll().stream()
                .filter(o -> q == null || o.getOrderId().toLowerCase(java.util.Locale.ROOT)
                        .contains(q.toLowerCase(java.util.Locale.ROOT)))
                .filter(o -> o.getTotalAmount() >= min && o.getTotalAmount() <= max)
                .sorted(comparator).skip(offset).limit(limit).toList();
        json.write(res, 200, result);
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (!isCollection(req)) throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        RestaurantOrder item = json.readValid(req, RestaurantOrder.class);
        if (!repository.addIfAbsent(item)) throw new ua.restaurant.repository.DuplicateIdentityException(item.getOrderId(), RestaurantOrder.class);
        res.setHeader("Location", req.getRequestURL().toString() + "/" + ApiSupport.encodePathSegment(item.getOrderId()));
        json.write(res, 201, item);
    }
    @Override protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String id = ApiSupport.identity(req);
        if (id == null) throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        RestaurantOrder item = json.readValid(req, RestaurantOrder.class);
        if (!item.getOrderId().equals(id)) throw new ApiException(400, "Bad Request", "Ідентифікатор у тілі не збігається з URL");
        if (!repository.replace(item)) throw new ApiException(404, "Not Found", "Замовлення не знайдено");
        json.write(res, 200, item);
    }
    @Override protected void doDelete(HttpServletRequest req, HttpServletResponse res) {
        String id = ApiSupport.identity(req);
        if (id == null) throw new ApiException(404, "Not Found", "Маршрут не знайдено");
        if (!repository.removeByIdentity(id)) throw new ApiException(404, "Not Found", "Замовлення не знайдено");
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
