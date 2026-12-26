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
@Tag(name = "Settings", description = "Company profile, GSTIN, seller state, and invoice numbering configuration")
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping
    public ResponseEntity<SettingsDtos.BusinessSettingsResponse> get() {
        return ResponseEntity.ok(settingsService.getSettings());
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SettingsDtos.BusinessSettingsResponse> update(
            @Valid @RequestBody SettingsDtos.BusinessSettingsRequest request
    ) {
        return ResponseEntity.ok(settingsService.updateSettings(request));
    }
}
