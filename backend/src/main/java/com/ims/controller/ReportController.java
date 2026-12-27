package com.ims.controller;

import com.ims.dto.ReportDtos;
import com.ims.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
@Tag(name = "Reports", description = "Tenant-scoped sales and pending payment reports")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/sales")
    public ResponseEntity<ReportDtos.SalesReportResponse> salesReport(
            @RequestParam(required = false) Long businessId,
            @RequestParam(defaultValue = "MONTHLY") String groupBy,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return ResponseEntity.ok(reportService.getSalesReport(businessId, groupBy, fromDate, toDate));
    }

    @GetMapping("/pending-payments")
    public ResponseEntity<ReportDtos.PendingPaymentReportResponse> pendingPaymentsReport(
            @RequestParam(required = false) Long businessId
    ) {
        return ResponseEntity.ok(reportService.getPendingPaymentReport(businessId));
    }
}
