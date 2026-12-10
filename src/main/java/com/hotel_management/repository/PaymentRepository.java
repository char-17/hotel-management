package com.hotel_management.repository;

import com.hotel_management.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /* What has been paid on an invoice, leaving out one payment (the one being edited, or none when
       given an id no payment has); the invoice's status and the overpayment check are based on it */
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p "
            + "WHERE p.invoice.invoiceId = :invoiceId AND p.paymentId <> :leftOutId")
    BigDecimal sumPaidOnInvoice(@Param("invoiceId") Long invoiceId, @Param("leftOutId") Long leftOutId);
}
