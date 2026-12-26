package com.ims.service;

import com.ims.dto.InvoiceDtos;
import com.ims.dto.PageResponse;
import com.ims.entity.*;
import com.ims.exception.BadRequestException;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.InvoiceRepository;
import com.ims.repository.PaymentRepository;
import com.ims.repository.ProductRepository;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ProductRepository productRepository;
    private final CustomerService customerService;
    private final SettingsService settingsService;
    private final GstCalculatorService gstCalculatorService;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<InvoiceDtos.InvoiceSummaryResponse> getInvoices(
            String search, InvoiceStatus status, Long customerId,
            LocalDate fromDate, LocalDate toDate, int page, int size
    ) {
        Page<Invoice> result = invoiceRepository.searchInvoices(
                search, status, customerId, fromDate, toDate,
                PageRequest.of(page, size, Sort.by("invoiceDate").descending().and(Sort.by("id").descending()))
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toInvoiceSummary).toList());
    }

    @Transactional(readOnly = true)
    public InvoiceDtos.InvoiceDetailResponse getInvoiceDetail(Long id) {
        Invoice invoice = findDetailOrThrow(id);
        List<Payment> payments = paymentRepository.findByInvoiceIdOrderByPaymentDateDescIdDesc(id);
        return mapper.toInvoiceDetail(invoice, payments);
    }

    @Transactional(readOnly = true)
    public InvoiceDtos.InvoiceTaxPreviewResponse previewTax(InvoiceDtos.InvoicePreviewRequest req) {
        Customer customer = customerService.findOrThrow(req.customerId());
        BusinessSettings settings = settingsService.getEntity();

        GstCalculatorService.InvoiceCalculationResult calc = gstCalculatorService.calculateInvoice(
                settings.getState(), customer.getState(), req.items()
        );

        List<InvoiceDtos.InvoiceItemResponse> itemResponses = new ArrayList<>();
        for (int i = 0; i < req.items().size(); i++) {
            InvoiceDtos.InvoiceItemRequest ir = req.items().get(i);
            GstCalculatorService.CalculatedLine line = calc.lines().get(i);
            itemResponses.add(new InvoiceDtos.InvoiceItemResponse(
                    null, ir.productId(), ir.productName(), ir.productCode(), ir.hsnSacCode(),
                    ir.quantity(), ir.unitPrice(),
                    line.discountPercent(), line.discountAmount(), line.taxableAmount(),
                    line.gstRate(), line.cgstRate(), line.cgstAmount(),
                    line.sgstRate(), line.sgstAmount(), line.igstRate(), line.igstAmount(),
                    line.lineTotal()
            ));
        }

        return new InvoiceDtos.InvoiceTaxPreviewResponse(
                calc.sellerState(), calc.placeOfSupply(), calc.gstType(),
                calc.subtotal(), calc.totalDiscount(), calc.taxableAmount(),
                calc.cgstAmount(), calc.sgstAmount(), calc.igstAmount(),
                calc.totalTax(), calc.grandTotal(), itemResponses
        );
    }

    @Transactional
    public InvoiceDtos.InvoiceDetailResponse createInvoice(InvoiceDtos.InvoiceRequest req) {
        validateDates(req.invoiceDate(), req.dueDate());
        Customer customer = customerService.findOrThrow(req.customerId());
        BusinessSettings settings = settingsService.getEntity();
        User currentUser = securityUtils.getCurrentUserOrThrow();

        String invoiceNumber = settingsService.generateNextInvoiceNumber(req.invoiceDate().getYear());
        while (invoiceRepository.existsByInvoiceNumber(invoiceNumber)) {
            invoiceNumber = settingsService.generateNextInvoiceNumber(req.invoiceDate().getYear());
        }

        InvoiceStatus status = resolveInitialStatus(req.saveAsDraft(), req.dueDate());

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNumber)
                .customer(customer)
                .invoiceDate(req.invoiceDate())
                .dueDate(req.dueDate())
                .status(status)
                .notes(blankToNull(req.notes()))
                .paidAmount(BigDecimal.ZERO)
                .createdBy(currentUser)
                .build();

        applyCalculationAndItems(invoice, settings.getState(), customer.getState(), req.items());
        invoice.setBalanceAmount(invoice.getGrandTotal());

        Invoice saved = invoiceRepository.save(invoice);
        return mapper.toInvoiceDetail(saved, List.of());
    }

    @Transactional
    public InvoiceDtos.InvoiceDetailResponse updateInvoice(Long id, InvoiceDtos.InvoiceRequest req) {
        validateDates(req.invoiceDate(), req.dueDate());
        Invoice invoice = findDetailOrThrow(id);
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Cancelled invoices cannot be edited");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Invoices with recorded payments cannot be modified");
        }

        Customer customer = customerService.findOrThrow(req.customerId());
        BusinessSettings settings = settingsService.getEntity();

        invoice.setCustomer(customer);
        invoice.setInvoiceDate(req.invoiceDate());
        invoice.setDueDate(req.dueDate());
        invoice.setNotes(blankToNull(req.notes()));
        invoice.setStatus(resolveInitialStatus(req.saveAsDraft(), req.dueDate()));

        applyCalculationAndItems(invoice, settings.getState(), customer.getState(), req.items());
        invoice.setBalanceAmount(invoice.getGrandTotal().subtract(invoice.getPaidAmount()));

        Invoice saved = invoiceRepository.save(invoice);
        return mapper.toInvoiceDetail(saved, paymentRepository.findByInvoiceIdOrderByPaymentDateDescIdDesc(id));
    }

    @Transactional
    public InvoiceDtos.InvoiceDetailResponse finalizeInvoice(Long id) {
        Invoice invoice = findDetailOrThrow(id);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new BadRequestException("Only draft invoices can be finalized/issued");
        }
        InvoiceStatus newStatus = invoice.getDueDate().isBefore(LocalDate.now())
                ? InvoiceStatus.OVERDUE
                : InvoiceStatus.UNPAID;
        invoice.setStatus(newStatus);
        Invoice saved = invoiceRepository.save(invoice);
        return mapper.toInvoiceDetail(saved, paymentRepository.findByInvoiceIdOrderByPaymentDateDescIdDesc(id));
    }

    @Transactional
    public InvoiceDtos.InvoiceDetailResponse cancelInvoice(Long id) {
        Invoice invoice = findDetailOrThrow(id);
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Invoice is already cancelled");
        }
        if (invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new ConflictException("Cannot cancel an invoice with recorded payments. Remove payments first if permitted.");
        }
        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setBalanceAmount(BigDecimal.ZERO);
        Invoice saved = invoiceRepository.save(invoice);
        return mapper.toInvoiceDetail(saved, List.of());
    }

    @Transactional
    public void deleteDraftInvoice(Long id) {
        Invoice invoice = findOrThrow(id);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ConflictException("Only draft invoices can be deleted. Issued invoices must be cancelled instead.");
        }
        if (paymentRepository.existsByInvoiceId(id)) {
            throw new ConflictException("Cannot delete invoice with recorded payments");
        }
        invoiceRepository.delete(invoice);
    }

    @Transactional
    public int markOverdueInvoices() {
        List<Invoice> overdue = invoiceRepository.findNewlyOverdue(LocalDate.now());
        for (Invoice inv : overdue) {
            inv.setStatus(InvoiceStatus.OVERDUE);
        }
        if (!overdue.isEmpty()) {
            invoiceRepository.saveAll(overdue);
        }
        return overdue.size();
    }

    public Invoice findOrThrow(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + id));
    }

    public Invoice findDetailOrThrow(Long id) {
        return invoiceRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + id));
    }

    private void applyCalculationAndItems(
            Invoice invoice,
            String sellerState,
            String customerState,
            List<InvoiceDtos.InvoiceItemRequest> itemRequests
    ) {
        GstCalculatorService.InvoiceCalculationResult calc = gstCalculatorService.calculateInvoice(
                sellerState, customerState, itemRequests
        );

        invoice.setSellerState(calc.sellerState());
        invoice.setPlaceOfSupply(calc.placeOfSupply());
        invoice.setGstType(calc.gstType());
        invoice.setSubtotal(calc.subtotal());
        invoice.setTotalDiscount(calc.totalDiscount());
        invoice.setTaxableAmount(calc.taxableAmount());
        invoice.setCgstAmount(calc.cgstAmount());
        invoice.setSgstAmount(calc.sgstAmount());
        invoice.setIgstAmount(calc.igstAmount());
        invoice.setTotalTax(calc.totalTax());
        invoice.setGrandTotal(calc.grandTotal());

        List<InvoiceItem> items = new ArrayList<>(itemRequests.size());
        for (int i = 0; i < itemRequests.size(); i++) {
            InvoiceDtos.InvoiceItemRequest ir = itemRequests.get(i);
            GstCalculatorService.CalculatedLine line = calc.lines().get(i);
            Product product = null;
            if (ir.productId() != null) {
                product = productRepository.findById(ir.productId())
                        .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + ir.productId()));
            }
            InvoiceItem item = InvoiceItem.builder()
                    .product(product)
                    .productName(ir.productName().trim())
                    .productCode(blankToNull(ir.productCode()))
                    .hsnSacCode(blankToNull(ir.hsnSacCode()))
                    .quantity(ir.quantity())
                    .unitPrice(ir.unitPrice())
                    .build();
            gstCalculatorService.applyLineCalculation(item, line);
            items.add(item);
        }
        invoice.replaceItems(items);
    }

    private void validateDates(LocalDate invoiceDate, LocalDate dueDate) {
        if (dueDate.isBefore(invoiceDate)) {
            throw new BadRequestException("Due date cannot be earlier than invoice date");
        }
    }

    private InvoiceStatus resolveInitialStatus(boolean saveAsDraft, LocalDate dueDate) {
        if (saveAsDraft) {
            return InvoiceStatus.DRAFT;
        }
        return dueDate.isBefore(LocalDate.now()) ? InvoiceStatus.OVERDUE : InvoiceStatus.UNPAID;
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
