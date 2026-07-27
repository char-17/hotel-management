package com.hotel_management.controller;

import com.hotel_management.model.Invoice;
import com.hotel_management.service.InvoiceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.access.prepost.PreAuthorize;

@RestController
/* Standardized: /api/invoices — was /invoices */
@RequestMapping("/api/invoices")
/* Admins and managers can manage invoices */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class InvoiceController {

    private final InvoiceService invoiceService;

    /* Constructor injection — replaces @Autowired field injection */
    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @PostMapping
    public ResponseEntity<Invoice> createInvoice(@RequestBody Invoice invoice) {
        return ResponseEntity.ok(invoiceService.createInvoice(invoice));
    }

    @GetMapping("/{invoiceId}")
    public ResponseEntity<Invoice> getInvoice(@PathVariable Long invoiceId) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(invoiceService.getInvoiceById(invoiceId));
    }

    @PutMapping("/{invoiceId}")
    public ResponseEntity<Invoice> updateInvoice(@PathVariable Long invoiceId, @RequestBody Invoice invoiceDetails) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(invoiceService.updateInvoice(invoiceId, invoiceDetails));
    }

    @DeleteMapping("/{invoiceId}")
    public ResponseEntity<Void> deleteInvoice(@PathVariable Long invoiceId) {
        invoiceService.deleteInvoice(invoiceId);
        return ResponseEntity.noContent().build();
    }

    /* Paginated invoices list — e.g. GET /api/invoices?page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<Invoice>> listInvoices(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(invoiceService.listInvoices(pageable));
    }
}
