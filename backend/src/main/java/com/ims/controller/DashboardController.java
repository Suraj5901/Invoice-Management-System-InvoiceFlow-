package com.ims.controller;

import com.ims.dto.ReportDtos;
import com.ims.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "KPI summary and recent activity")
public class DashboardController {

    private final ReportService reportService;

    @GetMapping
    public ResponseEntity<ReportDtos.DashboardResponse> dashboard() {
        return ResponseEntity.ok(reportService.getDashboard());
    }
}
