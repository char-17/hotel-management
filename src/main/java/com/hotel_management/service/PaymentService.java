package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Invoice;
import com.hotel_management.model.Payment;
import com.hotel_management.repository.InvoiceRepository;
import com.hotel_management.repository.PaymentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    /* The invoice is loaded by id: one given only by id was answered with 500 */
    private final InvoiceRepository invoiceRepository;
    /* Every payment change moves its invoice's status along */
    private final InvoiceSettlement settlement;

    public PaymentService(PaymentRepository paymentRepository, InvoiceRepository invoiceRepository,
                          InvoiceSettlement settlement) {
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.settlement = settlement;
    }

    @Transactional
    public Payment createPayment(Payment payment) {
        /* Creating never overwrites: with the id and version of an existing payment, save() updated it */
        payment.setPaymentId(null);
        payment.setVersion(null);
        Invoice invoice = findInvoice(payment.getInvoice());
        if (invoice != null) {
            settlement.requireRoomFor(invoice, payment.getAmount(), null);
        }
        payment.setInvoice(invoice);
        Payment saved = paymentRepository.save(payment);
        if (invoice != null) {
            settlement.settle(invoice);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Payment getPaymentById(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new MyResourceNotFoundException("Payment not found with id: " + paymentId));
    }

    @Transactional
    public Payment updatePayment(Long paymentId, Payment paymentDetails) {
        /* Fetch existing payment or throw 404 */
        Payment payment = getPaymentById(paymentId);
        VersionCheck.requireCurrent(paymentDetails.getVersion(), payment.getVersion());
        Invoice previousInvoice = payment.getInvoice();
        Invoice invoice = findInvoice(paymentDetails.getInvoice());
        if (invoice != null) {
            settlement.requireRoomFor(invoice, paymentDetails.getAmount(), paymentId);
        }
        payment.setPaymentDate(paymentDetails.getPaymentDate());
        payment.setAmount(paymentDetails.getAmount());
        payment.setPaymentMethod(paymentDetails.getPaymentMethod());
        payment.setInvoice(invoice);
        Payment saved = paymentRepository.save(payment);
        /* Both invoices follow when a payment moves from one to another */
        if (invoice != null) {
            settlement.settle(invoice);
        }
        if (previousInvoice != null && previousInvoice != invoice) {
            settlement.settle(previousInvoice);
        }
        return saved;
    }

    /* Optional link; when given, the stored invoice is used, never the copy in the request */
    private Invoice findInvoice(Invoice requested) {
        if (requested == null || requested.getInvoiceId() == null) {
            return null;
        }
        return invoiceRepository.findById(requested.getInvoiceId())
                .orElseThrow(() -> new MyResourceNotFoundException("Invoice not found with id: " + requested.getInvoiceId()));
    }

    @Transactional
    public void deletePayment(Long paymentId) {
        Payment payment = getPaymentById(paymentId);
        Invoice invoice = payment.getInvoice();
        paymentRepository.delete(payment);
        /* A paid invoice whose payment is removed is open again */
        if (invoice != null) {
            settlement.settle(invoice);
        }
    }

    /* Paginated list of all payments */
    @Transactional(readOnly = true)
    public Page<Payment> listPayments(Pageable pageable) {
        return paymentRepository.findAll(pageable);
    }
}
