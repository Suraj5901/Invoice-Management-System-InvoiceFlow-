package com.ims.service;

import com.ims.entity.Invoice;
import com.ims.entity.InvoiceTemplateType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Seller-based template dispatcher.
 * Looks up the exact renderer for {@code invoice.getInvoiceTemplate()} (snapshotted from the seller business).
 */
@Component
public class InvoiceTemplateRegistry {

    private final Map<InvoiceTemplateType, InvoiceTemplateRenderer> renderers = new EnumMap<>(InvoiceTemplateType.class);

    public InvoiceTemplateRegistry(List<InvoiceTemplateRenderer> rendererList) {
        for (InvoiceTemplateRenderer r : rendererList) {
            renderers.put(r.templateType(), r);
        }
    }

    public byte[] render(Invoice invoice) {
        InvoiceTemplateType type = invoice.getInvoiceTemplate() != null
                ? invoice.getInvoiceTemplate()
                : InvoiceTemplateType.PROFESSIONAL_BLUE;
        InvoiceTemplateRenderer renderer = renderers.getOrDefault(
                type,
                renderers.get(InvoiceTemplateType.PROFESSIONAL_BLUE)
        );
        return renderer.render(invoice);
    }
}
