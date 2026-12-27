package com.ims.service;

import com.ims.dto.InvoiceDtos;
import com.ims.dto.PageResponse;
import com.ims.entity.*;
import com.ims.exception.BadRequestException;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.BusinessRepository;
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
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "invoiceDate", "dueDate", "invoiceNumber", "grandTotal", "balanceAmount", "status", "createdAt"
    );

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ProductRepository productRepository;
    private final BusinessRepository businessRepository;
    private final CustomerService customerService;
    private final BusinessService businessService;
    private final GstCalculatorService gstCalculatorService;
    private final AuditLogService auditLogService;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<InvoiceDtos.InvoiceSummaryResponse> getInvoices(
            Long requestedBusinessId, String search, InvoiceStatus status, String paymentStatus,
            Long customerId, LocalDate fromDate, LocalDate toDate,
            int page, int size, String sortBy, String sortDir
    ) {
        Long scopedBusinessId = securityUtils.resolveOptionalBusinessId(requestedBusinessId);
        Long createdByFilter = null;
        if (securityUtils.isBusinessStaff()) {
            // Staff see invoices belonging to their business; keep full business history visible
            // for billing continuity while enforcing business isolation strictly.
            createdByFilter = null;
        }
        String safeSort = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "invoiceDate";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, safeSort).and(Sort.by(Sort.Direction.DESC, "id"));

        Page<Invoice> result = invoiceRepository.searchInvoices(
                scopedBusinessId, createdByFilter, search, status,
                paymentStatus != null ? paymentStatus.trim().toUpperCase() : null,
                customerId, fromDate, toDate,
                PageRequest.of(page, size, sort)
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toInvoiceSummary).toList());
    }

    @Transactional(readOnly = true)
    public InvoiceDtos.InvoiceDetailResponse getInvoiceDetail(Long id) {
        Invoice invoice = findDetailScopedOrThrow(id);
        List<Payment> payments = paymentRepository.findByInvoiceIdAndBusinessIdOrderByPaymentDateDescIdDesc(
                id, invoice.getBusiness().getId()
        );
        return mapper.toInvoiceDetail(invoice, payments);
    }

    @Transactional(readOnly = true)
    public InvoiceDtos.InvoiceTaxPreviewResponse previewTax(Long requestedBusinessId, InvoiceDtos.InvoicePreviewRequest req) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
        Customer customer = customerService.findScopedOrThrow(req.customerId(), businessId);

        GstCalculatorService.InvoiceCalculationResult calc = gstCalculatorService.calculateInvoice(
                business.getState(), customer.getState(), req.items()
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
        Long businessId = securityUtils.requireBusinessId(req.businessId());
        Business business = businessService.findOrThrow(businessId);
        Customer customer = customerService.findScopedOrThrow(req.customerId(), businessId);
        User currentUser = securityUtils.getCurrentUserOrThrow();

        String invoiceNumber = businessService.generateNextInvoiceNumber(businessId, req.invoiceDate().getYear());
        while (invoiceRepository.existsByBusinessIdAndInvoiceNumber(businessId, invoiceNumber)) {
            invoiceNumber = businessService.generateNextInvoiceNumber(businessId, req.invoiceDate().getYear());
        }

        InvoiceStatus status = resolveInitialStatus(req.saveAsDraft(), req.dueDate());
        InvoiceTemplateType template = req.invoiceTemplate() != null
                ? req.invoiceTemplate()
                : business.getDefaultInvoiceTemplate();

        Invoice invoice = Invoice.builder()
                .business(business)
                .invoiceNumber(invoiceNumber)
                .customer(customer)
                .invoiceTemplate(template)
                .challanNo(blankToNull(req.challanNo()))
                .invoiceDate(req.invoiceDate())
                .dueDate(req.dueDate())
                .status(status)
                .notes(blankToNull(req.notes()))
                .paidAmount(BigDecimal.ZERO)
                .createdBy(currentUser)
                .build();

        applySellerSnapshot(invoice, business);
        applyCalculationAndItems(invoice, business, customer.getState(), req.items());
        invoice.setBalanceAmount(invoice.getGrandTotal());

        Invoice saved = invoiceRepository.save(invoice);
        auditLogService.record(businessId, "CREATE_INVOICE", "Invoice", saved.getId(),
                "Created invoice " + saved.getInvoiceNumber() + " (" + saved.getStatus() + ")");
        return mapper.toInvoiceDetail(saved, List.of());
    }

    @Transactional
    public InvoiceDtos.InvoiceDetailResponse updateInvoice(Long id, InvoiceDtos.InvoiceRequest req) {
        validateDates(req.invoiceDate(), req.dueDate());
        Invoice invoice = findDetailScopedOrThrow(id);
        Long businessId = invoice.getBusiness().getId();

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Cancelled invoices cannot be edited");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Invoices with recorded payments cannot be modified");
        }
        if (invoice.getStatus() != InvoiceStatus.DRAFT && securityUtils.isBusinessStaff()) {
            throw new BadRequestException("Issued invoices cannot be edited by staff. Contact your business administrator.");
        }

        Business business = businessService.findOrThrow(businessId);
        Customer customer = customerService.findScopedOrThrow(req.customerId(), businessId);

        invoice.setCustomer(customer);
        invoice.setInvoiceDate(req.invoiceDate());
        invoice.setDueDate(req.dueDate());
        invoice.setChallanNo(blankToNull(req.challanNo()));
        invoice.setNotes(blankToNull(req.notes()));
        invoice.setStatus(resolveInitialStatus(req.saveAsDraft(), req.dueDate()));
        if (req.invoiceTemplate() != null) {
            invoice.setInvoiceTemplate(req.invoiceTemplate());
        }
        if (invoice.getStatus() == InvoiceStatus.DRAFT) {
            applySellerSnapshot(invoice, business);
        }

        applyCalculationAndItems(invoice, business, customer.getState(), req.items());
        invoice.setBalanceAmount(invoice.getGrandTotal().subtract(invoice.getPaidAmount()));

        Invoice saved = invoiceRepository.save(invoice);
        auditLogService.record(businessId, "UPDATE_INVOICE", "Invoice", saved.getId(),
                "Updated invoice " + saved.getInvoiceNumber());
        return mapper.toInvoiceDetail(saved,
                paymentRepository.findByInvoiceIdAndBusinessIdOrderByPaymentDateDescIdDesc(id, businessId));
    }

    @Transactional
    public InvoiceDtos.InvoiceDetailResponse finalizeInvoice(Long id) {
        Invoice invoice = findDetailScopedOrThrow(id);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new BadRequestException("Only draft invoices can be finalized/issued");
        }
        // Snapshot seller info at the exact moment of issuing
        applySellerSnapshot(invoice, invoice.getBusiness());
        InvoiceStatus newStatus = invoice.getDueDate().isBefore(LocalDate.now())
                ? InvoiceStatus.OVERDUE
                : InvoiceStatus.UNPAID;
        invoice.setStatus(newStatus);
        Invoice saved = invoiceRepository.save(invoice);
        auditLogService.record(saved.getBusiness().getId(), "ISSUE_INVOICE", "Invoice", saved.getId(),
                "Issued invoice " + saved.getInvoiceNumber());
        return mapper.toInvoiceDetail(saved,
                paymentRepository.findByInvoiceIdAndBusinessIdOrderByPaymentDateDescIdDesc(id, saved.getBusiness().getId()));
    }

    @Transactional
    public InvoiceDtos.InvoiceDetailResponse cancelInvoice(Long id) {
        Invoice invoice = findDetailScopedOrThrow(id);
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Invoice is already cancelled");
        }
        if (invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new ConflictException("Cannot cancel an invoice with recorded payments. Remove payments first if permitted.");
        }
        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setBalanceAmount(BigDecimal.ZERO);
        Invoice saved = invoiceRepository.save(invoice);
        auditLogService.record(saved.getBusiness().getId(), "CANCEL_INVOICE", "Invoice", saved.getId(),
                "Cancelled invoice " + saved.getInvoiceNumber());
        return mapper.toInvoiceDetail(saved, List.of());
    }

    @Transactional
    public void deleteDraftInvoice(Long id) {
        Invoice invoice = findDetailScopedOrThrow(id);
        Long businessId = invoice.getBusiness().getId();
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ConflictException("Only draft invoices can be deleted. Issued invoices must be cancelled instead.");
        }
        if (paymentRepository.existsByInvoiceIdAndBusinessId(id, businessId)) {
            throw new ConflictException("Cannot delete invoice with recorded payments");
        }
        invoiceRepository.delete(invoice);
        auditLogService.record(businessId, "DELETE_DRAFT_INVOICE", "Invoice", id,
                "Deleted draft " + invoice.getInvoiceNumber());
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

    public Invoice findDetailScopedOrThrow(Long id) {
        if (securityUtils.isSuperAdmin()) {
            return invoiceRepository.findDetailById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + id));
        }
        Long businessId = securityUtils.requireBusinessId(null);
        return invoiceRepository.findDetailByIdAndBusinessId(id, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + id));
    }

    private void applySellerSnapshot(Invoice invoice, Business b) {
        invoice.setSellerName(b.getName());
        invoice.setSellerLegalName(b.getLegalName());
        invoice.setSellerGstin(b.getGstin());
        invoice.setSellerAddress(b.getAddress());
        invoice.setSellerCity(b.getCity());
        invoice.setSellerState(b.getState());
        invoice.setSellerPincode(b.getPincode());
        invoice.setSellerEmail(b.getEmail());
        invoice.setSellerPhone(b.getPhone());
        invoice.setSellerBankName(b.getBankName());
        invoice.setSellerBankBranch(b.getBankBranch());
        invoice.setSellerBankAccountNo(b.getBankAccountNo());
        invoice.setSellerBankIfsc(b.getBankIfsc());
        invoice.setSellerTerms(b.getTermsAndConditions());
    }

    private void applyCalculationAndItems(
            Invoice invoice,
            Business business,
            String customerState,
            List<InvoiceDtos.InvoiceItemRequest> itemRequests
    ) {
        GstCalculatorService.InvoiceCalculationResult calc = gstCalculatorService.calculateInvoice(
                business.getState(), customerState, itemRequests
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

        Long businessId = business.getId();
        List<InvoiceItem> items = new ArrayList<>(itemRequests.size());
        for (int i = 0; i < itemRequests.size(); i++) {
            InvoiceDtos.InvoiceItemRequest ir = itemRequests.get(i);
            GstCalculatorService.CalculatedLine line = calc.lines().get(i);
            Product product = null;
            if (ir.productId() != null) {
                product = productRepository.findByIdAndBusinessId(ir.productId(), businessId)
                        .orElseThrow(() -> new ResourceNotFoundException("Product not found in your business with id: " + ir.productId()));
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
