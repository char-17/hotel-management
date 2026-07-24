package com.hotel_management.model;

import jakarta.persistence.*;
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
    private Integer numberOfGuests;
    private String status;

    @ManyToOne
    @JoinColumn(name = "guestID")
    private Guest guest;

    @ManyToOne
    @JoinColumn(name = "roomID")
    private Room room;
}
