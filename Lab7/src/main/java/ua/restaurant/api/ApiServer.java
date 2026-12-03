package ua.restaurant.api;

import jakarta.servlet.DispatcherType;
import org.eclipse.jetty.ee10.servlet.FilterHolder;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import ua.restaurant.repository.RestaurantOrderRepository;
import ua.restaurant.repository.RestaurantTableRepository;
import java.util.EnumSet;

public final class ApiServer {
    private final Server server;
    public ApiServer(int port, RestaurantTableRepository tables, RestaurantOrderRepository orders, JsonSupport json) {
        server = new Server(port);
        ServletContextHandler context = new ServletContextHandler();
        context.setContextPath("/");
        context.addServlet(new ServletHolder(new RestaurantTableServlet(tables, json)), "/api/tables/*");
        context.addServlet(new ServletHolder(new RestaurantOrderServlet(orders, json)), "/api/orders/*");
        context.addServlet(new ServletHolder(new ApiNotFoundServlet()), "/api/*");
        context.addFilter(new FilterHolder(new RequestLoggingFilter()), "/*", EnumSet.of(DispatcherType.REQUEST));
        context.addFilter(new FilterHolder(new ErrorHandlingFilter(json)), "/*", EnumSet.of(DispatcherType.REQUEST));
        server.setHandler(context);
    }
    public void start() throws Exception { server.start(); }
    public void stop() throws Exception { server.stop(); }
    public void join() throws InterruptedException { server.join(); }
    public int port() {
        return ((org.eclipse.jetty.server.ServerConnector) server.getConnectors()[0]).getLocalPort();
    }
}
