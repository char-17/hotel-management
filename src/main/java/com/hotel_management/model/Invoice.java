package com.hotel_management.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
public class Invoice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long invoiceId;

    /* Optimistic locking — prevents lost updates on concurrent modifications */
    @Version
    private Long version;

    /* BigDecimal for monetary values — prevents floating-point rounding errors.
       An invoice of -500 marked PAID was accepted and counted as revenue */
    @NotNull(message = "Amount is required")
    @PositiveOrZero(message = "Amount cannot be negative")
    private BigDecimal amount;
    /* LocalDate instead of java.util.Date */
    @NotNull(message = "Invoice date is required")
    private LocalDate date;
    /* Enum stored as string in DB — compile-time safety for payment tracking */
    @NotNull(message = "Payment status is required")
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    /* One invoice per reservation: the join column is unique in the database */
    @OneToOne
    @JoinColumn(name = "reservationId")
    private Reservation reservation;
}
