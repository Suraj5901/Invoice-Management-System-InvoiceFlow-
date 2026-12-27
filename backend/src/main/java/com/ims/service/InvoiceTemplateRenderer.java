package com.ims.service;

import com.ims.entity.Invoice;
import com.ims.entity.InvoiceTemplateType;

public interface InvoiceTemplateRenderer {
    InvoiceTemplateType templateType();
    byte[] render(Invoice invoice);
}
