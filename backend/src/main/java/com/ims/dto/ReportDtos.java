package com.ims.dto;

import com.ims.entity.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ReportDtos {
    private ReportDtos() {}

    public record MonthlySalesPoint(
            String month,
            long invoiceCount,
            BigDecimal totalSales,
            BigDecimal totalTax
    ) {}

    public record BusinessSummaryStat(
            Long businessId,
            String businessName,
            String gstin,
            boolean active,
            long invoiceCount,
            BigDecimal totalSales,
            BigDecimal pendingAmount
    ) {}

    public record DashboardResponse(
            String scope, // SYSTEM | BUSINESS | STAFF
            String businessName,
            long totalBusinesses,
            long activeBusinesses,
            long totalInvoices,
            BigDecimal totalSales,
            BigDecimal monthlySalesTotal,
            BigDecimal totalPaymentsReceived,
            BigDecimal pendingPayments,
            long totalCustomers,
            long paidInvoices,
            long unpaidInvoices,
            long overdueInvoices,
            long draftInvoices,
            List<MonthlySalesPoint> monthlySales,
            List<InvoiceDtos.InvoiceSummaryResponse> recentInvoices,
            List<BusinessSummaryStat> businessStats
    ) {}

    public record SalesReportRow(
            String period,
            long invoiceCount,
            BigDecimal taxableAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal totalTax,
            BigDecimal grandTotal,
            BigDecimal paidAmount
    ) {}

    public record SalesReportResponse(
            String groupBy,
            LocalDate fromDate,
            LocalDate toDate,
            long totalInvoices,
            BigDecimal totalTaxableAmount,
            BigDecimal totalCgst,
            BigDecimal totalSgst,
            BigDecimal totalIgst,
            BigDecimal totalTax,
            BigDecimal grandTotalSales,
            BigDecimal totalCollected,
            List<SalesReportRow> rows
    ) {}

    public record PendingPaymentRow(
            Long invoiceId,
            String invoiceNumber,
            Long customerId,
            String customerName,
            String customerMobile,
            LocalDate invoiceDate,
            LocalDate dueDate,
            InvoiceStatus status,
            boolean overdue,
            long daysOverdue,
            BigDecimal grandTotal,
            BigDecimal paidAmount,
            BigDecimal balanceAmount
    ) {}

    public record PendingPaymentReportResponse(
            long totalPendingInvoices,
            long overdueCount,
            BigDecimal totalInvoiceAmount,
            BigDecimal totalPaidAmount,
            BigDecimal totalOutstandingAmount,
            List<PendingPaymentRow> items
    ) {}
}
