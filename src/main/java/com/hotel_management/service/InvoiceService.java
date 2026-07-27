package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Invoice;
import com.hotel_management.repository.InvoiceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;

    public InvoiceService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional
    public Invoice createInvoice(Invoice invoice) {
        return invoiceRepository.save(invoice);
    }

    @Transactional(readOnly = true)
    public Invoice getInvoiceById(Long invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new MyResourceNotFoundException("Invoice not found with id: " + invoiceId));
    }

    @Transactional
    public Invoice updateInvoice(Long invoiceId, Invoice invoiceDetails) {
        /* Fetch existing invoice or throw 404 */
        Invoice invoice = getInvoiceById(invoiceId);
        invoice.setAmount(invoiceDetails.getAmount());
        invoice.setDate(invoiceDetails.getDate());
        invoice.setPaymentStatus(invoiceDetails.getPaymentStatus());
        invoice.setReservation(invoiceDetails.getReservation());
        return invoiceRepository.save(invoice);
    }

    @Transactional
    public void deleteInvoice(Long invoiceId) {
        if (!invoiceRepository.existsById(invoiceId)) {
            throw new MyResourceNotFoundException("Invoice not found with id: " + invoiceId);
        }
        invoiceRepository.deleteById(invoiceId);
    }

    /* Paginated list of all invoices */
    @Transactional(readOnly = true)
    public Page<Invoice> listInvoices(Pageable pageable) {
        return invoiceRepository.findAll(pageable);
    }
}
