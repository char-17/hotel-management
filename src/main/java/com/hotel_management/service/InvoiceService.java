package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Invoice;
import com.hotel_management.model.Reservation;
import com.hotel_management.repository.InvoiceRepository;
import com.hotel_management.repository.ReservationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    /* The reservation is loaded by id: one given only by id was answered with 500 */
    private final ReservationRepository reservationRepository;
    /* The payment status is worked out from the payments, never taken from the request */
    private final InvoiceSettlement settlement;

    public InvoiceService(InvoiceRepository invoiceRepository, ReservationRepository reservationRepository,
                          InvoiceSettlement settlement) {
        this.invoiceRepository = invoiceRepository;
        this.reservationRepository = reservationRepository;
        this.settlement = settlement;
    }

    @Transactional
    public Invoice createInvoice(Invoice invoice) {
        /* Creating never overwrites: with the id and version of an existing invoice, save() updated it */
        invoice.setInvoiceId(null);
        invoice.setVersion(null);
        invoice.setReservation(findReservation(invoice.getReservation(), null));
        return settlement.settle(invoiceRepository.save(invoice));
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
        VersionCheck.requireCurrent(invoiceDetails.getVersion(), invoice.getVersion());
        settlement.requireAmountCoversPayments(invoice, invoiceDetails.getAmount());
        invoice.setAmount(invoiceDetails.getAmount());
        invoice.setDate(invoiceDetails.getDate());
        invoice.setReservation(findReservation(invoiceDetails.getReservation(), invoiceId));
        /* A changed amount can settle or reopen the invoice */
        return settlement.settle(invoice);
    }

    /* Optional link. A reservation has one invoice at most (unique in the database), so a second one is
       refused with its number; ownId skips the invoice being edited */
    private Reservation findReservation(Reservation requested, Long ownId) {
        if (requested == null || requested.getReservationId() == null) {
            return null;
        }
        Long reservationId = requested.getReservationId();
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new MyResourceNotFoundException("Reservation not found with id: " + reservationId));
        invoiceRepository.findByReservationReservationId(reservationId)
                .filter(other -> !other.getInvoiceId().equals(ownId))
                .ifPresent(other -> {
                    throw new IllegalArgumentException("Reservation " + reservationId
                            + " already has invoice #" + other.getInvoiceId());
                });
        return reservation;
    }

    /* deleteInvoice removed — Greek tax law requires sequential invoice numbering;
       deleting an invoice would break the sequence and is illegal. */

    /* Paginated list of all invoices */
    @Transactional(readOnly = true)
    public Page<Invoice> listInvoices(Pageable pageable) {
        return invoiceRepository.findAll(pageable);
    }
}
