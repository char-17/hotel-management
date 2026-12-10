package com.hotel_management.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reservationId;

    /* LocalDate instead of java.util.Date — consistent with Booking entity and modern JPA practice */
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    /* One guest unless the request says otherwise; zero guests was accepted. The upper limit is the
       room's capacity, checked in ReservationService */
    @NotNull(message = "Number of guests is required")
    @Min(value = 1, message = "A reservation needs at least one guest")
    private Integer numberOfGuests = 1;
    /* Enum stored as string in DB — compile-time safety for reservation lifecycle */
    @Enumerated(EnumType.STRING)
    private ReservationStatus status = ReservationStatus.PENDING;

    /* Optimistic locking — prevents lost updates on concurrent modifications */
    @Version
    private Long version;

    @ManyToOne
    @JoinColumn(name = "guestID")
    private Guest guest;

    @ManyToOne
    @JoinColumn(name = "roomID")
    private Room room;
}
