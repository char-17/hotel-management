package com.hotel_management.service;

import com.hotel_management.model.Invoice;
import com.hotel_management.model.PaymentStatus;
import com.hotel_management.repository.InvoiceRepository;
import com.hotel_management.repository.PaymentRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/* An invoice is PAID exactly when its payments cover it. Before, the status was typed by hand: a payment
   of 500 on an invoice of 200 was accepted and the invoice stayed PENDING, and the revenue figures,
   which count PAID invoices, did not match the money received. Used by invoices and payments alike */
@Service
public class InvoiceSettlement {

    /* No payment has this id; used when no payment is left out of a sum */
    private static final Long NO_PAYMENT = -1L;

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;

    public InvoiceSettlement(PaymentRepository paymentRepository, InvoiceRepository invoiceRepository) {
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
    }

    /* A payment may not take an invoice over its amount. paymentId is the payment being edited, so its
       old amount is not counted twice */
    public void requireRoomFor(Invoice invoice, BigDecimal amount, Long paymentId) {
        BigDecimal left = amountOf(invoice).subtract(paidOn(invoice, paymentId));
        if (amount != null && amount.compareTo(left) > 0) {
            throw new IllegalArgumentException("Invoice #" + invoice.getInvoiceId() + " has "
                    + left.max(BigDecimal.ZERO) + " left to pay");
        }
    }

    /* An invoice cannot be lowered below what has already been paid on it */
    public void requireAmountCoversPayments(Invoice invoice, BigDecimal newAmount) {
        BigDecimal paid = paidOn(invoice, null);
        if (newAmount != null && newAmount.compareTo(paid) < 0) {
            throw new IllegalArgumentException("Invoice #" + invoice.getInvoiceId() + " already has "
                    + paid + " paid; the amount cannot be lower");
        }
    }

    /* Sets the status from the payments and saves the invoice */
    public Invoice settle(Invoice invoice) {
        boolean covered = paidOn(invoice, null).compareTo(amountOf(invoice)) >= 0;
        invoice.setPaymentStatus(covered ? PaymentStatus.PAID : PaymentStatus.PENDING);
        return invoiceRepository.save(invoice);
    }

    private BigDecimal paidOn(Invoice invoice, Long leftOutPaymentId) {
        if (invoice.getInvoiceId() == null) {
            return BigDecimal.ZERO;
        }
        return paymentRepository.sumPaidOnInvoice(invoice.getInvoiceId(),
                leftOutPaymentId == null ? NO_PAYMENT : leftOutPaymentId);
    }

    /* Rows stored before amounts became required may have none */
    private static BigDecimal amountOf(Invoice invoice) {
        return invoice.getAmount() == null ? BigDecimal.ZERO : invoice.getAmount();
    }
}
