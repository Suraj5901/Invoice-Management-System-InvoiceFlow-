package com.ims.service;

import com.ims.dto.ReportDtos;
import com.ims.entity.Invoice;
import com.ims.entity.InvoiceStatus;
import com.ims.mapper.EntityMapper;
import com.ims.repository.CustomerRepository;
import com.ims.repository.InvoiceRepository;
import com.ims.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final List<InvoiceStatus> EXCLUDED_FROM_SALES = List.of(
            InvoiceStatus.DRAFT, InvoiceStatus.CANCELLED
    );
    private static final List<InvoiceStatus> PENDING_STATUSES = List.of(
            InvoiceStatus.UNPAID, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.OVERDUE
    );
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yyyy");

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public ReportDtos.DashboardResponse getDashboard() {
        long totalInvoices = invoiceRepository.count();
        BigDecimal totalSales = scale(invoiceRepository.sumTotalSalesExcluding(EXCLUDED_FROM_SALES));
        BigDecimal totalPayments = scale(paymentRepository.sumTotalPayments());
        BigDecimal pendingPayments = scale(invoiceRepository.sumPendingAmount(PENDING_STATUSES));
        long totalCustomers = customerRepository.countByActiveTrue();

        long paidCount = invoiceRepository.countByStatus(InvoiceStatus.PAID);
        long unpaidCount = invoiceRepository.countByStatus(InvoiceStatus.UNPAID)
                + invoiceRepository.countByStatus(InvoiceStatus.PARTIALLY_PAID);
        long overdueCount = invoiceRepository.countByStatus(InvoiceStatus.OVERDUE);
        long draftCount = invoiceRepository.countByStatus(InvoiceStatus.DRAFT);

        YearMonth current = YearMonth.now();
        YearMonth startMonth = current.minusMonths(5);
        List<Invoice> recentRange = invoiceRepository.findForSalesReport(
                EXCLUDED_FROM_SALES, startMonth.atDay(1), current.atEndOfMonth()
        );

        Map<YearMonth, BigDecimal> salesByMonth = new LinkedHashMap<>();
        Map<YearMonth, BigDecimal> taxByMonth = new LinkedHashMap<>();
        Map<YearMonth, Long> countByMonth = new LinkedHashMap<>();
        for (int i = 0; i < 6; i++) {
            YearMonth ym = startMonth.plusMonths(i);
            salesByMonth.put(ym, BigDecimal.ZERO);
            taxByMonth.put(ym, BigDecimal.ZERO);
            countByMonth.put(ym, 0L);
        }
        for (Invoice inv : recentRange) {
            YearMonth ym = YearMonth.from(inv.getInvoiceDate());
            if (salesByMonth.containsKey(ym)) {
                salesByMonth.put(ym, salesByMonth.get(ym).add(inv.getGrandTotal()));
                taxByMonth.put(ym, taxByMonth.get(ym).add(inv.getTotalTax()));
                countByMonth.put(ym, countByMonth.get(ym) + 1);
            }
        }

        List<ReportDtos.MonthlySalesPoint> monthlySales = salesByMonth.keySet().stream()
                .map(ym -> new ReportDtos.MonthlySalesPoint(
                        ym.format(MONTH_LABEL),
                        countByMonth.get(ym),
                        scale(salesByMonth.get(ym)),
                        scale(taxByMonth.get(ym))
                ))
                .toList();

        var recentInvoices = invoiceRepository.findTop6ByOrderByCreatedAtDesc()
                .stream()
                .map(mapper::toInvoiceSummary)
                .toList();

        return new ReportDtos.DashboardResponse(
                totalInvoices,
                totalSales,
                totalPayments,
                pendingPayments,
                totalCustomers,
                paidCount,
                unpaidCount,
                overdueCount,
                draftCount,
                monthlySales,
                recentInvoices
        );
    }

    @Transactional(readOnly = true)
    public ReportDtos.SalesReportResponse getSalesReport(String groupBy, LocalDate fromDate, LocalDate toDate) {
        String normalizedGroup = (groupBy == null || groupBy.isBlank()) ? "MONTHLY" : groupBy.trim().toUpperCase();
        List<Invoice> invoices = invoiceRepository.findForSalesReport(EXCLUDED_FROM_SALES, fromDate, toDate);

        Map<String, List<Invoice>> buckets = new LinkedHashMap<>();
        for (Invoice inv : invoices) {
            String key = switch (normalizedGroup) {
                case "DAILY" -> inv.getInvoiceDate().toString();
                case "YEARLY" -> String.valueOf(inv.getInvoiceDate().getYear());
                default -> YearMonth.from(inv.getInvoiceDate()).toString();
            };
            buckets.computeIfAbsent(key, k -> new ArrayList<>()).add(inv);
        }

        BigDecimal totalTaxable = BigDecimal.ZERO;
        BigDecimal totalCgst = BigDecimal.ZERO;
        BigDecimal totalSgst = BigDecimal.ZERO;
        BigDecimal totalIgst = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal grandSales = BigDecimal.ZERO;
        BigDecimal totalCollected = BigDecimal.ZERO;

        List<ReportDtos.SalesReportRow> rows = new ArrayList<>();
        for (Map.Entry<String, List<Invoice>> entry : buckets.entrySet()) {
            BigDecimal rTaxable = BigDecimal.ZERO;
            BigDecimal rCgst = BigDecimal.ZERO;
            BigDecimal rSgst = BigDecimal.ZERO;
            BigDecimal rIgst = BigDecimal.ZERO;
            BigDecimal rTax = BigDecimal.ZERO;
            BigDecimal rGrand = BigDecimal.ZERO;
            BigDecimal rPaid = BigDecimal.ZERO;

            for (Invoice inv : entry.getValue()) {
                rTaxable = rTaxable.add(inv.getTaxableAmount());
                rCgst = rCgst.add(inv.getCgstAmount());
                rSgst = rSgst.add(inv.getSgstAmount());
                rIgst = rIgst.add(inv.getIgstAmount());
                rTax = rTax.add(inv.getTotalTax());
                rGrand = rGrand.add(inv.getGrandTotal());
                rPaid = rPaid.add(inv.getPaidAmount());
            }

            rows.add(new ReportDtos.SalesReportRow(
                    entry.getKey(),
                    entry.getValue().size(),
                    scale(rTaxable), scale(rCgst), scale(rSgst), scale(rIgst),
                    scale(rTax), scale(rGrand), scale(rPaid)
            ));

            totalTaxable = totalTaxable.add(rTaxable);
            totalCgst = totalCgst.add(rCgst);
            totalSgst = totalSgst.add(rSgst);
            totalIgst = totalIgst.add(rIgst);
            totalTax = totalTax.add(rTax);
            grandSales = grandSales.add(rGrand);
            totalCollected = totalCollected.add(rPaid);
        }

        return new ReportDtos.SalesReportResponse(
                normalizedGroup,
                fromDate,
                toDate,
                invoices.size(),
                scale(totalTaxable), scale(totalCgst), scale(totalSgst), scale(totalIgst),
                scale(totalTax), scale(grandSales), scale(totalCollected),
                rows
        );
    }

    @Transactional(readOnly = true)
    public ReportDtos.PendingPaymentReportResponse getPendingPaymentReport() {
        List<Invoice> pending = invoiceRepository.findPendingInvoices(PENDING_STATUSES);
        LocalDate today = LocalDate.now();

        BigDecimal totalInvAmt = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        long overdueCount = 0;

        List<ReportDtos.PendingPaymentRow> items = new ArrayList<>();
        for (Invoice inv : pending) {
            boolean isOverdue = inv.getDueDate().isBefore(today) || inv.getStatus() == InvoiceStatus.OVERDUE;
            long daysOverdue = inv.getDueDate().isBefore(today)
                    ? ChronoUnit.DAYS.between(inv.getDueDate(), today)
                    : 0;
            if (isOverdue) {
                overdueCount++;
            }

            items.add(new ReportDtos.PendingPaymentRow(
                    inv.getId(),
                    inv.getInvoiceNumber(),
                    inv.getCustomer().getId(),
                    inv.getCustomer().getName(),
                    inv.getCustomer().getMobile(),
                    inv.getInvoiceDate(),
                    inv.getDueDate(),
                    inv.getStatus(),
                    isOverdue,
                    daysOverdue,
                    scale(inv.getGrandTotal()),
                    scale(inv.getPaidAmount()),
                    scale(inv.getBalanceAmount())
            ));

            totalInvAmt = totalInvAmt.add(inv.getGrandTotal());
            totalPaid = totalPaid.add(inv.getPaidAmount());
            totalOutstanding = totalOutstanding.add(inv.getBalanceAmount());
        }

        return new ReportDtos.PendingPaymentReportResponse(
                items.size(),
                overdueCount,
                scale(totalInvAmt),
                scale(totalPaid),
                scale(totalOutstanding),
                items
        );
    }

    private BigDecimal scale(BigDecimal val) {
        return (val == null ? BigDecimal.ZERO : val).setScale(2, RoundingMode.HALF_UP);
    }
}
