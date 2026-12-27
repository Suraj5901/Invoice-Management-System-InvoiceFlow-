package com.ims.controller;

import com.ims.dto.InvoiceDtos;
import com.ims.dto.PageResponse;
import com.ims.entity.InvoiceStatus;
import com.ims.service.InvoiceService;
import com.ims.service.PdfInvoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoices", description = "Tenant-scoped GST invoices, history filters, and seller-template PDF generation")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final PdfInvoiceService pdfInvoiceService;

    @GetMapping
    public ResponseEntity<PageResponse<InvoiceDtos.InvoiceSummaryResponse>> list(
            @RequestParam(required = false) Long businessId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "invoiceDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(invoiceService.getInvoices(
                businessId, search, status, paymentStatus, customerId, fromDate, toDate, page, size, sortBy, sortDir
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceDtos.InvoiceDetailResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.getInvoiceDetail(id));
    }

    @PostMapping("/preview-tax")
    public ResponseEntity<InvoiceDtos.InvoiceTaxPreviewResponse> previewTax(
            @RequestParam(required = false) Long businessId,
            @Valid @RequestBody InvoiceDtos.InvoicePreviewRequest request
    ) {
        return ResponseEntity.ok(invoiceService.previewTax(businessId, request));
    }

    @PostMapping
    public ResponseEntity<InvoiceDtos.InvoiceDetailResponse> create(@Valid @RequestBody InvoiceDtos.InvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.createInvoice(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InvoiceDtos.InvoiceDetailResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody InvoiceDtos.InvoiceRequest request
    ) {
        return ResponseEntity.ok(invoiceService.updateInvoice(id, request));
    }

    @PostMapping("/{id}/finalize")
    public ResponseEntity<InvoiceDtos.InvoiceDetailResponse> finalizeDraft(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.finalizeInvoice(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<InvoiceDtos.InvoiceDetailResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.cancelInvoice(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ADMIN')")
    public ResponseEntity<Void> deleteDraft(@PathVariable Long id) {
        invoiceService.deleteDraftInvoice(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/pdf")
    @Operation(summary = "Generate downloadable or inline preview PDF using the seller business's invoice template")
    public ResponseEntity<byte[]> downloadPdf(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean inline
    ) {
        InvoiceDtos.InvoiceDetailResponse detail = invoiceService.getInvoiceDetail(id);
        byte[] pdfBytes = pdfInvoiceService.generateInvoicePdf(id);
        String filename = detail.invoiceNumber().replaceAll("[^a-zA-Z0-9\\-_]", "_") + ".pdf";

        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(filename)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(pdfBytes);
    }
}
