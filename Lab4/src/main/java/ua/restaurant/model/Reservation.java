package ua.restaurant.model;

import ua.restaurant.util.RestaurantUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Mutable reservation because its status can change during its lifecycle.
 * Identity is defined by the table and the reserved time slot.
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
        this.customer = RestaurantUtils.requireNotNull(customer, "Клієнт");
        this.table = RestaurantUtils.requireNotNull(table, "Столик");
        this.reservationDate = RestaurantUtils.requireNotNull(reservationDate, "Дата бронювання");
        this.startTime = RestaurantUtils.requireNotNull(startTime, "Час початку");
        this.endTime = RestaurantUtils.requireNotNull(endTime, "Час завершення");

        if (!this.endTime.isAfter(this.startTime)) {
            throw new IllegalArgumentException(
                    "Час завершення має бути пізніше за час початку: "
                            + this.endTime + " (початок=" + this.startTime + ")");
        }

        this.guestCount = RestaurantUtils.requireInRange(
                guestCount, 1, table.capacity(), "Кількість гостей");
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
        this.status = RestaurantUtils.requireNotNull(status, "Статус бронювання");
    }

    /** Two reservations identify the same slot when table, date and time interval match. */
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
