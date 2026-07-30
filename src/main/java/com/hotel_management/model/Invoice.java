package com.hotel_management.model;

import jakarta.persistence.*;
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

    /* BigDecimal for monetary values — prevents floating-point rounding errors */
    private BigDecimal amount;
    /* LocalDate instead of java.util.Date */
    private LocalDate date;
    /* Enum stored as string in DB — compile-time safety for payment tracking */
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @OneToOne
    @JoinColumn(name = "reservationId")
    private Reservation reservation;
}
