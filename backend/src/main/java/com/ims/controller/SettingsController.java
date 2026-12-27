package com.ims.controller;

import com.ims.dto.SettingsDtos;
import com.ims.service.SettingsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
@Tag(name = "Settings", description = "Tenant business profile, GSTIN, seller state, logo, and default invoice template")
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping
    public ResponseEntity<SettingsDtos.BusinessSettingsResponse> get(
            @RequestParam(required = false) Long businessId
    ) {
        return ResponseEntity.ok(settingsService.getSettings(businessId));
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<SettingsDtos.BusinessSettingsResponse> update(
            @RequestParam(required = false) Long businessId,
            @Valid @RequestBody SettingsDtos.BusinessSettingsRequest request
    ) {
        return ResponseEntity.ok(settingsService.updateSettings(businessId, request));
    }
}
