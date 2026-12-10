package com.hotel_management.repository;

import com.hotel_management.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    /* A reservation has one invoice at most; check-out and manual invoices both look here first */
    Optional<Invoice> findByReservationReservationId(Long reservationId);

    /* Sum of all paid invoices — total revenue for the dashboard.
       UPPER() removed: paymentStatus is now an enum stored as exact-case STRING. */
    @Query("SELECT COALESCE(SUM(i.amount), 0) FROM Invoice i WHERE i.paymentStatus = 'PAID'")
    BigDecimal sumPaidAmount();

    /* Sum of all pending invoices — outstanding balance */
    @Query("SELECT COALESCE(SUM(i.amount), 0) FROM Invoice i WHERE i.paymentStatus = 'PENDING'")
    BigDecimal sumPendingAmount();

    /* Revenue per day within a date range — for revenue reports */
    @Query("SELECT i.date, COALESCE(SUM(i.amount), 0), COUNT(i) FROM Invoice i " +
            "WHERE i.paymentStatus = 'PAID' AND i.date BETWEEN :from AND :to " +
            "GROUP BY i.date ORDER BY i.date")
    List<Object[]> revenueByDateRange(@Param("from") LocalDate from, @Param("to") LocalDate to);

    /* Total revenue within a date range */
    @Query("SELECT COALESCE(SUM(i.amount), 0) FROM Invoice i " +
            "WHERE i.paymentStatus = 'PAID' AND i.date BETWEEN :from AND :to")
    BigDecimal sumPaidAmountBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
