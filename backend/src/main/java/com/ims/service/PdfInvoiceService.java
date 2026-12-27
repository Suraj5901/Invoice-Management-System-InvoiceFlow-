package com.ims.service;

import com.ims.entity.Invoice;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates PDF bytes for a tenant-scoped invoice using the SELLER business's
 * snapshotted invoice template via {@link InvoiceTemplateRegistry}.
 */
@Service
@RequiredArgsConstructor
public class PdfInvoiceService {

    private final InvoiceService invoiceService;
    private final InvoiceTemplateRegistry templateRegistry;

    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(Long invoiceId) {
        Invoice invoice = invoiceService.findDetailScopedOrThrow(invoiceId);
        return templateRegistry.render(invoice);
    }
}
