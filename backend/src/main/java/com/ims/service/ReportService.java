package com.ims.service;

import com.ims.dto.ReportDtos;
import com.ims.entity.Business;
import com.ims.entity.Invoice;
import com.ims.entity.InvoiceStatus;
import com.ims.entity.User;
import com.ims.mapper.EntityMapper;
import com.ims.repository.BusinessRepository;
import com.ims.repository.CustomerRepository;
import com.ims.repository.InvoiceRepository;
import com.ims.repository.PaymentRepository;
import com.ims.security.SecurityUtils;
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

    private final BusinessRepository businessRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public ReportDtos.DashboardResponse getDashboard(Long requestedBusinessId) {
        User user = securityUtils.getCurrentUserOrThrow();

        // SUPER_ADMIN system-wide view when no specific businessId requested
        if (securityUtils.isSuperAdmin() && requestedBusinessId == null) {
            return buildSystemDashboard();
        }

        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        Business business = businessRepository.findById(businessId).orElseThrow();

        if (securityUtils.isBusinessStaff()) {
            return buildStaffDashboard(business, user);
        }
        return buildBusinessDashboard(business);
    }

    private ReportDtos.DashboardResponse buildSystemDashboard() {
        long totalBiz = businessRepository.count();
        long activeBiz = businessRepository.countByActiveTrue();
        long totalInvoices = invoiceRepository.count();
        BigDecimal totalSales = scale(invoiceRepository.sumTotalSalesExcluding(null, EXCLUDED_FROM_SALES));
        BigDecimal totalPayments = scale(paymentRepository.sumTotalPayments(null));
        BigDecimal pending = scale(invoiceRepository.sumPendingAmount(null, PENDING_STATUSES));

        List<ReportDtos.BusinessSummaryStat> stats = businessRepository.findAllByOrderByNameAsc().stream()
                .map(b -> new ReportDtos.BusinessSummaryStat(
                        b.getId(), b.getName(), b.getGstin(), Boolean.TRUE.equals(b.getActive()),
                        invoiceRepository.countByBusinessId(b.getId()),
                        scale(invoiceRepository.sumTotalSalesExcluding(b.getId(), EXCLUDED_FROM_SALES)),
                        scale(invoiceRepository.sumPendingAmount(b.getId(), PENDING_STATUSES))
                ))
                .toList();

        var recent = invoiceRepository.findTop6ByOrderByCreatedAtDesc()
                .stream().map(mapper::toInvoiceSummary).toList();

        return new ReportDtos.DashboardResponse(
                "SYSTEM", "All Businesses (Super Admin)",
                totalBiz, activeBiz,
                totalInvoices, totalSales, totalSales, totalPayments, pending,
                0, 0, 0, 0, 0,
                List.of(), recent, stats
        );
    }

    private ReportDtos.DashboardResponse buildStaffDashboard(Business business, User user) {
        Long bizId = business.getId();
        long myInvoices = invoiceRepository.countByBusinessIdAndCreatedById(bizId, user.getId());
        long totalCustomers = customerRepository.countByBusinessIdAndActiveTrue(bizId);
        var recent = invoiceRepository.findTop6ByBusinessIdAndCreatedByIdOrderByCreatedAtDesc(bizId, user.getId())
                .stream().map(mapper::toInvoiceSummary).toList();

        return new ReportDtos.DashboardResponse(
                "STAFF", business.getName(),
                1, Boolean.TRUE.equals(business.getActive()) ? 1 : 0,
                myInvoices, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                totalCustomers, 0, 0, 0, 0,
                List.of(), recent, List.of()
        );
    }

    private ReportDtos.DashboardResponse buildBusinessDashboard(Business business) {
        Long businessId = business.getId();
        long totalInvoices = invoiceRepository.countByBusinessId(businessId);
        BigDecimal totalSales = scale(invoiceRepository.sumTotalSalesExcluding(businessId, EXCLUDED_FROM_SALES));
        YearMonth current = YearMonth.now();
        BigDecimal thisMonthSales = scale(invoiceRepository.sumSalesInRange(
                businessId, EXCLUDED_FROM_SALES, current.atDay(1), current.atEndOfMonth()
        ));
        BigDecimal totalPayments = scale(paymentRepository.sumTotalPayments(businessId));
        BigDecimal pendingPayments = scale(invoiceRepository.sumPendingAmount(businessId, PENDING_STATUSES));
        long totalCustomers = customerRepository.countByBusinessIdAndActiveTrue(businessId);

        long paidCount = invoiceRepository.countByBusinessIdAndStatus(businessId, InvoiceStatus.PAID);
        long unpaidCount = invoiceRepository.countByBusinessIdAndStatus(businessId, InvoiceStatus.UNPAID)
                + invoiceRepository.countByBusinessIdAndStatus(businessId, InvoiceStatus.PARTIALLY_PAID);
        long overdueCount = invoiceRepository.countByBusinessIdAndStatus(businessId, InvoiceStatus.OVERDUE);
        long draftCount = invoiceRepository.countByBusinessIdAndStatus(businessId, InvoiceStatus.DRAFT);

        YearMonth startMonth = current.minusMonths(5);
        List<Invoice> recentRange = invoiceRepository.findForSalesReport(
                businessId, EXCLUDED_FROM_SALES, startMonth.atDay(1), current.atEndOfMonth()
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

        var recentInvoices = invoiceRepository.findTop6ByBusinessIdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(mapper::toInvoiceSummary)
                .toList();

        return new ReportDtos.DashboardResponse(
                "BUSINESS", business.getName(),
                1, Boolean.TRUE.equals(business.getActive()) ? 1 : 0,
                totalInvoices, totalSales, thisMonthSales, totalPayments, pendingPayments,
                totalCustomers, paidCount, unpaidCount, overdueCount, draftCount,
                monthlySales, recentInvoices, List.of()
        );
    }

    @Transactional(readOnly = true)
    public ReportDtos.SalesReportResponse getSalesReport(Long requestedBusinessId, String groupBy, LocalDate fromDate, LocalDate toDate) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        String normalizedGroup = (groupBy == null || groupBy.isBlank()) ? "MONTHLY" : groupBy.trim().toUpperCase();
        List<Invoice> invoices = invoiceRepository.findForSalesReport(businessId, EXCLUDED_FROM_SALES, fromDate, toDate);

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
                normalizedGroup, fromDate, toDate, invoices.size(),
                scale(totalTaxable), scale(totalCgst), scale(totalSgst), scale(totalIgst),
                scale(totalTax), scale(grandSales), scale(totalCollected), rows
        );
    }

    @Transactional(readOnly = true)
    public ReportDtos.PendingPaymentReportResponse getPendingPaymentReport(Long requestedBusinessId) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        List<Invoice> pending = invoiceRepository.findPendingInvoices(businessId, PENDING_STATUSES);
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
            if (isOverdue) overdueCount++;

            items.add(new ReportDtos.PendingPaymentRow(
                    inv.getId(), inv.getInvoiceNumber(),
                    inv.getCustomer().getId(), inv.getCustomer().getName(), inv.getCustomer().getMobile(),
                    inv.getInvoiceDate(), inv.getDueDate(), inv.getStatus(), isOverdue, daysOverdue,
                    scale(inv.getGrandTotal()), scale(inv.getPaidAmount()), scale(inv.getBalanceAmount())
            ));

            totalInvAmt = totalInvAmt.add(inv.getGrandTotal());
            totalPaid = totalPaid.add(inv.getPaidAmount());
            totalOutstanding = totalOutstanding.add(inv.getBalanceAmount());
        }

        return new ReportDtos.PendingPaymentReportResponse(
                items.size(), overdueCount,
                scale(totalInvAmt), scale(totalPaid), scale(totalOutstanding), items
        );
    }

    private BigDecimal scale(BigDecimal val) {
        return (val == null ? BigDecimal.ZERO : val).setScale(2, RoundingMode.HALF_UP);
    }
}
