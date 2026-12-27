package com.ims.controller;

import com.ims.dto.BusinessDtos;
import com.ims.dto.PageResponse;
import com.ims.service.BusinessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/businesses")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Businesses", description = "SUPER_ADMIN-only multi-tenant business management")
public class BusinessController {

    private final BusinessService businessService;

    @GetMapping
    @Operation(summary = "List businesses with pagination and search")
    public ResponseEntity<PageResponse<BusinessDtos.BusinessResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(businessService.list(search, active, page, size));
    }

    @GetMapping("/all")
    @Operation(summary = "List all businesses for admin dropdown filters")
    public ResponseEntity<List<BusinessDtos.BusinessResponse>> listAll() {
        return ResponseEntity.ok(businessService.listAllSimple());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BusinessDtos.BusinessResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(businessService.getById(id));
    }

    @PostMapping
    @Operation(summary = "Create a new business tenant and its initial BUSINESS_ADMIN account")
    public ResponseEntity<BusinessDtos.BusinessResponse> create(@Valid @RequestBody BusinessDtos.BusinessCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(businessService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BusinessDtos.BusinessResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody BusinessDtos.BusinessUpdateRequest request
    ) {
        return ResponseEntity.ok(businessService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<BusinessDtos.BusinessResponse> toggleStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(businessService.toggleActive(id, active));
    }
}
