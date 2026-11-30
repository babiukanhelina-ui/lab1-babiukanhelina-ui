package ua.restaurant.model;

import ua.restaurant.util.RestaurantUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Mutable reservation because its status can change during its lifecycle.
 * Identity is the table number and the reserved time slot.
 */
public class Reservation {

    private final Customer customer;
    private final RestaurantTable table;
    private final LocalDate reservationDate;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final int guestCount;
    private ReservationStatus status;

    public Reservation(Customer customer, RestaurantTable table, LocalDate reservationDate,
                       LocalTime startTime, LocalTime endTime, int guestCount,
                       ReservationStatus status) {
        this.customer = RestaurantUtils.requireNotNull(customer, "Customer");
        this.table = RestaurantUtils.requireNotNull(table, "Restaurant table");
        this.reservationDate = RestaurantUtils.requireNotNull(reservationDate, "Reservation date");
        this.startTime = RestaurantUtils.requireNotNull(startTime, "Start time");
        this.endTime = RestaurantUtils.requireNotNull(endTime, "End time");
        if (!this.endTime.isAfter(this.startTime)) {
            throw new IllegalArgumentException(
                    "End time expected to be later than start time, got: "
                            + this.endTime + " (start=" + this.startTime + ")");
        }
        this.guestCount = RestaurantUtils.requireInRange(
                guestCount, 1, table.capacity(), "Guest count");
        setStatus(status);
    }

    public Customer getCustomer() {
        return customer;
    }

    public RestaurantTable getTable() {
        return table;
    }

    public LocalDate getReservationDate() {
        return reservationDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public int getGuestCount() {
        return guestCount;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public final void setStatus(ReservationStatus status) {
        this.status = RestaurantUtils.requireNotNull(status, "Reservation status");
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (object == null || getClass() != object.getClass()) {
            return false;
        }
        Reservation that = (Reservation) object;
        return table.tableNumber() == that.table.tableNumber()
                && reservationDate.equals(that.reservationDate)
                && startTime.equals(that.startTime)
                && endTime.equals(that.endTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(table.tableNumber(), reservationDate, startTime, endTime);
    }

    @Override
    public String toString() {
        return "Reservation{" +
                "customer=" + customer.name() +
                ", tableNumber=" + table.tableNumber() +
                ", reservationDate=" + reservationDate +
                ", startTime=" + startTime +
                ", endTime=" + endTime +
                ", guestCount=" + guestCount +
                ", status=" + status +
                '}';
    }
}
