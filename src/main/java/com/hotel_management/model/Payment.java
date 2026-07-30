package com.hotel_management.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    /* Optimistic locking — prevents lost updates on concurrent modifications */
    @Version
    private Long version;

    /* LocalDate instead of java.util.Date */
    private LocalDate paymentDate;
    /* BigDecimal for monetary values */
    private BigDecimal amount;
    private String paymentMethod;

    @ManyToOne
    @JoinColumn(name = "invoiceId")
    private Invoice invoice;
}
