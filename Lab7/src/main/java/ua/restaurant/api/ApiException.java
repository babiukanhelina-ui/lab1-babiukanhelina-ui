package ua.restaurant.api;

public class ApiException extends RuntimeException {
    private final int status;
    private final String title;

    public ApiException(int status, String title, String message) {
        super(message);
        this.status = status;
        this.title = title;
    }
    public int status() { return status; }
    public String title() { return title; }
}
