package com.ims.config;

import com.ims.service.InvoiceService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OverdueStatusScheduler {

    private static final Logger log = LoggerFactory.getLogger(OverdueStatusScheduler.class);
    private final InvoiceService invoiceService;

    @Scheduled(cron = "0 5 0 * * *")
    public void refreshOverdueInvoices() {
        int updated = invoiceService.markOverdueInvoices();
        if (updated > 0) {
            log.info("Marked {} invoices as OVERDUE", updated);
        }
    }
}
