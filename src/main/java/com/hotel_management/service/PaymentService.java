package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Payment;
import com.hotel_management.repository.PaymentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment createPayment(Payment payment) {
        return paymentRepository.save(payment);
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
        payment.setPaymentDate(paymentDetails.getPaymentDate());
        payment.setAmount(paymentDetails.getAmount());
        payment.setPaymentMethod(paymentDetails.getPaymentMethod());
        payment.setInvoice(paymentDetails.getInvoice());
        return paymentRepository.save(payment);
    }

    @Transactional
    public void deletePayment(Long paymentId) {
        if (!paymentRepository.existsById(paymentId)) {
            throw new MyResourceNotFoundException("Payment not found with id: " + paymentId);
        }
        paymentRepository.deleteById(paymentId);
    }

    /* Paginated list of all payments */
    @Transactional(readOnly = true)
    public Page<Payment> listPayments(Pageable pageable) {
        return paymentRepository.findAll(pageable);
    }
}
