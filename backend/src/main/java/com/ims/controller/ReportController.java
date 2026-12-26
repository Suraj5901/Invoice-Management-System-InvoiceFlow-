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
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Reports", description = "Admin-only sales and pending payment reports")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/sales")
    public ResponseEntity<ReportDtos.SalesReportResponse> salesReport(
            @RequestParam(defaultValue = "MONTHLY") String groupBy,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return ResponseEntity.ok(reportService.getSalesReport(groupBy, fromDate, toDate));
    }

    @GetMapping("/pending-payments")
    public ResponseEntity<ReportDtos.PendingPaymentReportResponse> pendingPaymentsReport() {
        return ResponseEntity.ok(reportService.getPendingPaymentReport());
    }
}
