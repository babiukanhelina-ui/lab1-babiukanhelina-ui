package ua.restaurant.model;

/** Possible lifecycle states of a restaurant reservation. */
public enum ReservationStatus {
    PENDING(false),
    CONFIRMED(false),
    SEATED(false),
    COMPLETED(true),
    CANCELLED(true);

    private final boolean terminal;

    ReservationStatus(boolean terminal) {
        this.terminal = terminal;
    }

    public boolean isTerminal() {
        return terminal;
    }
}
