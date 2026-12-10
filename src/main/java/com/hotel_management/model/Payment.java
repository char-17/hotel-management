package com.hotel_management.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
    @NotNull(message = "Payment date is required")
    private LocalDate paymentDate;
    /* BigDecimal for monetary values; a payment of nothing or less is not a payment */
    @NotNull(message = "Payment amount is required")
    @Positive(message = "Payment amount must be greater than zero")
    private BigDecimal amount;
    @NotBlank(message = "Payment method is required")
    private String paymentMethod;

    @ManyToOne
    @JoinColumn(name = "invoiceId")
    private Invoice invoice;
}
