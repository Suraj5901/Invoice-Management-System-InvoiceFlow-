package com.ims.controller;

import com.ims.dto.CustomerDtos;
import com.ims.dto.PageResponse;
import com.ims.service.CustomerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Tenant-scoped customer directory and GSTIN management")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    public ResponseEntity<PageResponse<CustomerDtos.CustomerResponse>> list(
            @RequestParam(required = false) Long businessId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(customerService.getCustomers(businessId, search, state, active, page, size));
    }

    @GetMapping("/active")
    public ResponseEntity<List<CustomerDtos.CustomerResponse>> listActive(
            @RequestParam(required = false) Long businessId
    ) {
        return ResponseEntity.ok(customerService.getActiveCustomers(businessId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerDtos.CustomerResponse> getById(
            @PathVariable Long id,
            @RequestParam(required = false) Long businessId
    ) {
        return ResponseEntity.ok(customerService.getCustomerById(id, businessId));
    }

    @PostMapping
    public ResponseEntity<CustomerDtos.CustomerResponse> create(
            @RequestParam(required = false) Long businessId,
            @Valid @RequestBody CustomerDtos.CustomerRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.createCustomer(businessId, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CustomerDtos.CustomerResponse> update(
            @PathVariable Long id,
            @RequestParam(required = false) Long businessId,
            @Valid @RequestBody CustomerDtos.CustomerRequest request
    ) {
        return ResponseEntity.ok(customerService.updateCustomer(id, businessId, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestParam(required = false) Long businessId
    ) {
        customerService.deleteCustomer(id, businessId);
        return ResponseEntity.noContent().build();
    }
}
