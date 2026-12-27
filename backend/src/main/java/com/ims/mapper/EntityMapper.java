package com.ims.mapper;

import com.ims.dto.*;
import com.ims.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class EntityMapper {

    public <T, R> PageResponse<R> toPageResponse(Page<T> page, List<R> content) {
        return new PageResponse<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    public AuthDtos.UserResponse toUserResponse(User user) {
        return new AuthDtos.UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getActive(),
                user.getBusiness() != null ? user.getBusiness().getId() : null,
                user.getBusiness() != null ? user.getBusiness().getName() : null,
                user.getRoles().stream()
                        .map(r -> r.getName().name())
                        .collect(Collectors.toSet()),
                user.getCreatedAt()
        );
    }

    public BusinessDtos.BusinessResponse toBusinessResponse(Business b, long invoiceCount, long userCount) {
        return new BusinessDtos.BusinessResponse(
                b.getId(),
                b.getName(),
                b.getLegalName(),
                b.getGstin(),
                b.getAddress(),
                b.getCity(),
                b.getState(),
                b.getPincode(),
                b.getEmail(),
                b.getPhone(),
                b.getWebsite(),
                b.getLogoData(),
                b.getBankName(),
                b.getBankBranch(),
                b.getBankAccountNo(),
                b.getBankIfsc(),
                b.getTermsAndConditions(),
                b.getDefaultGstRate(),
                b.getDefaultPaymentTermsDays(),
                b.getDefaultInvoiceTemplate(),
                b.getInvoicePrefix(),
                b.getNextInvoiceNumber(),
                b.getActive(),
                invoiceCount,
                userCount,
                b.getCreatedAt(),
                b.getUpdatedAt()
        );
    }

    public CustomerDtos.CustomerResponse toCustomerResponse(Customer c) {
        return new CustomerDtos.CustomerResponse(
                c.getId(),
                c.getName(),
                c.getEmail(),
                c.getMobile(),
                c.getAddress(),
                c.getCity(),
                c.getState(),
                c.getPincode(),
                c.getGstin(),
                c.getActive(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    public ProductDtos.ProductResponse toProductResponse(Product p) {
        return new ProductDtos.ProductResponse(
                p.getId(),
                p.getName(),
                p.getProductCode(),
                p.getHsnSacCode(),
                p.getDescription(),
                p.getUnitPrice(),
                p.getGstRate(),
                p.getUnit(),
                p.getActive(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    public SettingsDtos.BusinessSettingsResponse toSettingsResponse(Business b) {
        return new SettingsDtos.BusinessSettingsResponse(
                b.getId(),
                b.getName(),
                b.getLegalName(),
                b.getAddress(),
                b.getCity(),
                b.getState(),
                b.getPincode(),
                b.getPhone(),
                b.getEmail(),
                b.getWebsite(),
                b.getLogoData(),
                b.getGstin(),
                b.getInvoicePrefix(),
                b.getNextInvoiceNumber(),
                b.getDefaultGstRate(),
                b.getDefaultPaymentTermsDays(),
                b.getDefaultInvoiceTemplate(),
                b.getBankName(),
                b.getBankBranch(),
                b.getBankAccountNo(),
                b.getBankIfsc(),
                b.getTermsAndConditions(),
                b.getUpdatedAt()
        );
    }

    public InvoiceDtos.InvoiceItemResponse toInvoiceItemResponse(InvoiceItem item) {
        return new InvoiceDtos.InvoiceItemResponse(
                item.getId(),
                item.getProduct() != null ? item.getProduct().getId() : null,
                item.getProductName(),
                item.getProductCode(),
                item.getHsnSacCode(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getDiscountPercent(),
                item.getDiscountAmount(),
                item.getTaxableAmount(),
                item.getGstRate(),
                item.getCgstRate(),
                item.getCgstAmount(),
                item.getSgstRate(),
                item.getSgstAmount(),
                item.getIgstRate(),
                item.getIgstAmount(),
                item.getLineTotal()
        );
    }

    public String derivePaymentStatus(Invoice inv) {
        if (inv.getStatus() == InvoiceStatus.CANCELLED) return "CANCELLED";
        if (inv.getStatus() == InvoiceStatus.DRAFT) return "DRAFT";
        if (inv.getBalanceAmount().compareTo(BigDecimal.ZERO) <= 0) return "PAID";
        if (inv.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) return "PARTIAL";
        return "UNPAID";
    }

    public InvoiceDtos.InvoiceSummaryResponse toInvoiceSummary(Invoice inv) {
        return new InvoiceDtos.InvoiceSummaryResponse(
                inv.getId(),
                inv.getBusiness().getId(),
                inv.getBusiness().getName(),
                inv.getInvoiceNumber(),
                inv.getCustomer().getId(),
                inv.getCustomer().getName(),
                inv.getCustomer().getGstin(),
                inv.getCustomer().getState(),
                inv.getGstType(),
                inv.getInvoiceTemplate(),
                inv.getInvoiceDate(),
                inv.getDueDate(),
                inv.getStatus(),
                derivePaymentStatus(inv),
                inv.getTaxableAmount(),
                inv.getTotalTax(),
                inv.getGrandTotal(),
                inv.getPaidAmount(),
                inv.getBalanceAmount(),
                inv.getCreatedBy() != null ? inv.getCreatedBy().getFullName() : "System",
                inv.getCreatedAt()
        );
    }

    public PaymentDtos.PaymentResponse toPaymentResponse(Payment p) {
        return new PaymentDtos.PaymentResponse(
                p.getId(),
                p.getInvoice().getId(),
                p.getInvoice().getInvoiceNumber(),
                p.getInvoice().getCustomer().getName(),
                p.getPaymentDate(),
                p.getAmount(),
                p.getPaymentMethod(),
                p.getTransactionReference(),
                p.getNotes(),
                p.getRecordedBy() != null ? p.getRecordedBy().getFullName() : "System",
                p.getCreatedAt()
        );
    }

    public InvoiceDtos.InvoiceDetailResponse toInvoiceDetail(Invoice inv, List<Payment> payments) {
        Customer c = inv.getCustomer();
        Business b = inv.getBusiness();
        return new InvoiceDtos.InvoiceDetailResponse(
                inv.getId(),
                b.getId(),
                b.getName(),
                inv.getInvoiceNumber(),
                inv.getChallanNo(),
                inv.getInvoiceTemplate(),
                c.getId(),
                c.getName(),
                c.getEmail(),
                c.getMobile(),
                c.getAddress(),
                c.getCity(),
                c.getState(),
                c.getPincode(),
                c.getGstin(),
                firstNonBlank(inv.getSellerName(), b.getName()),
                firstNonBlank(inv.getSellerLegalName(), b.getLegalName()),
                firstNonBlank(inv.getSellerGstin(), b.getGstin()),
                firstNonBlank(inv.getSellerAddress(), b.getAddress()),
                firstNonBlank(inv.getSellerCity(), b.getCity()),
                inv.getSellerState(),
                firstNonBlank(inv.getSellerPincode(), b.getPincode()),
                firstNonBlank(inv.getSellerEmail(), b.getEmail()),
                firstNonBlank(inv.getSellerPhone(), b.getPhone()),
                firstNonBlank(inv.getSellerBankName(), b.getBankName()),
                firstNonBlank(inv.getSellerBankBranch(), b.getBankBranch()),
                firstNonBlank(inv.getSellerBankAccountNo(), b.getBankAccountNo()),
                firstNonBlank(inv.getSellerBankIfsc(), b.getBankIfsc()),
                firstNonBlank(inv.getSellerTerms(), b.getTermsAndConditions()),
                inv.getPlaceOfSupply(),
                inv.getGstType(),
                inv.getInvoiceDate(),
                inv.getDueDate(),
                inv.getStatus(),
                derivePaymentStatus(inv),
                inv.getSubtotal(),
                inv.getTotalDiscount(),
                inv.getTaxableAmount(),
                inv.getCgstAmount(),
                inv.getSgstAmount(),
                inv.getIgstAmount(),
                inv.getTotalTax(),
                inv.getGrandTotal(),
                inv.getPaidAmount(),
                inv.getBalanceAmount(),
                inv.getNotes(),
                inv.getCreatedBy() != null ? inv.getCreatedBy().getFullName() : "System",
                inv.getItems().stream().map(this::toInvoiceItemResponse).toList(),
                payments.stream().map(this::toPaymentResponse).toList(),
                inv.getCreatedAt(),
                inv.getUpdatedAt()
        );
    }

    private String firstNonBlank(String snapshot, String fallback) {
        return (snapshot != null && !snapshot.isBlank()) ? snapshot : fallback;
    }
}
