package com.ims.controller;

import com.ims.dto.ReportDtos;
import com.ims.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Role- and tenant-scoped dashboard KPIs")
public class DashboardController {

    private final ReportService reportService;

    @GetMapping
    public ResponseEntity<ReportDtos.DashboardResponse> dashboard(
            @RequestParam(required = false) Long businessId
    ) {
        return ResponseEntity.ok(reportService.getDashboard(businessId));
    }
}
