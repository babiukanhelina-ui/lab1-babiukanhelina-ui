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
import java.io.IOException;

public final class RequestLoggingFilter implements Filter {
    private static final Logger LOG = LoggerFactory.getLogger(RequestLoggingFilter.class);
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        long started = System.nanoTime();
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        try {
            chain.doFilter(request, response);
        } finally {
            long elapsed = (System.nanoTime() - started) / 1_000_000;
            String line = "{} {}{} -> {} ({} ms)";
            Object[] args = {req.getMethod(), req.getRequestURI(),
                    req.getQueryString() == null ? "" : "?" + req.getQueryString(),
                    res.getStatus(), elapsed};
            if (res.getStatus() >= 500) LOG.error(line, args);
            else if (res.getStatus() >= 400) LOG.warn(line, args);
            else LOG.info(line, args);
        }
    }
}
