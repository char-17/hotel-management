package com.hotel_management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/* DTO for revenue report — revenue grouped by date */
public class RevenueReportDTO {

    private LocalDate date;
    private BigDecimal revenue;
    private long invoiceCount;

    public RevenueReportDTO(LocalDate date, BigDecimal revenue, long invoiceCount) {
        this.date = date;
        this.revenue = revenue;
        this.invoiceCount = invoiceCount;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }

    public long getInvoiceCount() { return invoiceCount; }
    public void setInvoiceCount(long invoiceCount) { this.invoiceCount = invoiceCount; }
}
