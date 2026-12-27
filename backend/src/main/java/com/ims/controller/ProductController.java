package com.ims.controller;

import com.ims.dto.PageResponse;
import com.ims.dto.ProductDtos;
import com.ims.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Tenant-scoped product catalog and GST rate configuration")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<PageResponse<ProductDtos.ProductResponse>> list(
            @RequestParam(required = false) Long businessId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) BigDecimal gstRate,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(productService.getProducts(businessId, search, gstRate, active, page, size));
    }

    @GetMapping("/active")
    public ResponseEntity<List<ProductDtos.ProductResponse>> listActive(
            @RequestParam(required = false) Long businessId
    ) {
        return ResponseEntity.ok(productService.getActiveProducts(businessId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDtos.ProductResponse> getById(
            @PathVariable Long id,
            @RequestParam(required = false) Long businessId
    ) {
        return ResponseEntity.ok(productService.getProductById(id, businessId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<ProductDtos.ProductResponse> create(
            @RequestParam(required = false) Long businessId,
            @Valid @RequestBody ProductDtos.ProductRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(businessId, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<ProductDtos.ProductResponse> update(
            @PathVariable Long id,
            @RequestParam(required = false) Long businessId,
            @Valid @RequestBody ProductDtos.ProductRequest request
    ) {
        return ResponseEntity.ok(productService.updateProduct(id, businessId, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<Void> toggleStatus(
            @PathVariable Long id,
            @RequestParam(required = false) Long businessId,
            @RequestParam boolean active
    ) {
        productService.toggleStatus(id, businessId, active);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestParam(required = false) Long businessId
    ) {
        productService.deleteProduct(id, businessId);
        return ResponseEntity.noContent().build();
    }
}
