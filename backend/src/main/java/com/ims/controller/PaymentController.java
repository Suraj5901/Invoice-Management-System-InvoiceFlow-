package com.ims.controller;

import com.ims.dto.PageResponse;
import com.ims.dto.PaymentDtos;
import com.ims.service.PaymentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Tenant-scoped payment recording and history")
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<PageResponse<PaymentDtos.PaymentResponse>> list(
            @RequestParam(required = false) Long businessId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long invoiceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(paymentService.getPayments(businessId, search, invoiceId, fromDate, toDate, page, size));
    }

    @GetMapping("/invoice/{invoiceId}")
    public ResponseEntity<List<PaymentDtos.PaymentResponse>> byInvoice(
            @PathVariable Long invoiceId,
            @RequestParam(required = false) Long businessId
    ) {
        return ResponseEntity.ok(paymentService.getPaymentsByInvoice(invoiceId, businessId));
    }

    @PostMapping
    public ResponseEntity<PaymentDtos.PaymentResponse> record(
            @RequestParam(required = false) Long businessId,
            @Valid @RequestBody PaymentDtos.PaymentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.recordPayment(businessId, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestParam(required = false) Long businessId
    ) {
        paymentService.deletePayment(id, businessId);
        return ResponseEntity.noContent().build();
    }
}
