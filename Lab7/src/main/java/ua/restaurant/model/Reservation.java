package ua.restaurant.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ua.restaurant.validation.ValidReservationTime;
import ua.restaurant.validation.ValidGuestCount;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

@ValidReservationTime
@ValidGuestCount
public class Reservation {
    @Valid
    @NotNull(message = "Необхідно вказати клієнта")
    private final Customer customer;
    @Valid
    @NotNull(message = "Необхідно вказати столик")
    private final RestaurantTable table;
    @NotNull(message = "Необхідно вказати дату бронювання")
    private final LocalDate reservationDate;
    @NotNull(message = "Необхідно вказати час початку")
    private final LocalTime startTime;
    @NotNull(message = "Необхідно вказати час завершення")
    private final LocalTime endTime;
    @Positive(message = "Кількість гостей має бути додатною")
    private final int guestCount;
    @NotNull(message = "Необхідно вказати статус бронювання")
    private final ReservationStatus status;

    @JsonCreator
    public Reservation(
            @JsonProperty("customer") Customer customer,
            @JsonProperty("table") RestaurantTable table,
            @JsonProperty("reservationDate") LocalDate reservationDate,
            @JsonProperty("startTime") LocalTime startTime,
            @JsonProperty("endTime") LocalTime endTime,
            @JsonProperty("guestCount") int guestCount,
            @JsonProperty("status") ReservationStatus status) {
        this.customer = customer;
        this.table = table;
        this.reservationDate = reservationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.guestCount = guestCount;
        this.status = status;
    }

    public Customer getCustomer() { return customer; }
    public RestaurantTable getTable() { return table; }
    public LocalDate getReservationDate() { return reservationDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public int getGuestCount() { return guestCount; }
    public ReservationStatus getStatus() { return status; }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (object == null || getClass() != object.getClass()) return false;
        Reservation that = (Reservation) object;
        return Objects.equals(table, that.table)
                && Objects.equals(reservationDate, that.reservationDate)
                && Objects.equals(startTime, that.startTime)
                && Objects.equals(endTime, that.endTime)
                && Objects.equals(customer, that.customer)
                && guestCount == that.guestCount
                && status == that.status;
    }

    @Override
    public int hashCode() {
        return Objects.hash(customer, table, reservationDate, startTime, endTime, guestCount, status);
    }
}
