package com.hotel_management.controller;

import com.hotel_management.model.Payment;
import com.hotel_management.service.PaymentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
/* Standardized: /api/payments — was /payments */
@RequestMapping("/api/payments")
/* Admins and managers can manage payments */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class PaymentController {

    private final PaymentService paymentService;

    /* Constructor injection — replaces @Autowired field injection */
    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<Payment> createPayment(@Valid @RequestBody Payment payment) {
        return ResponseEntity.ok(paymentService.createPayment(payment));
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<Payment> getPayment(@PathVariable Long paymentId) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(paymentService.getPaymentById(paymentId));
    }

    @PutMapping("/{paymentId}")
    public ResponseEntity<Payment> updatePayment(@PathVariable Long paymentId, @Valid @RequestBody Payment paymentDetails) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(paymentService.updatePayment(paymentId, paymentDetails));
    }

    @DeleteMapping("/{paymentId}")
    public ResponseEntity<Void> deletePayment(@PathVariable Long paymentId) {
        paymentService.deletePayment(paymentId);
        return ResponseEntity.noContent().build();
    }

    /* Paginated payments list — e.g. GET /api/payments?page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<Payment>> listPayments(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(paymentService.listPayments(pageable));
    }
}
