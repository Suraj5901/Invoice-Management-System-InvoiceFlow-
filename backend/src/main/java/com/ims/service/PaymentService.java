package com.ims.service;

import com.ims.dto.PageResponse;
import com.ims.dto.PaymentDtos;
import com.ims.entity.Invoice;
import com.ims.entity.InvoiceStatus;
import com.ims.entity.Payment;
import com.ims.entity.User;
import com.ims.exception.BadRequestException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.InvoiceRepository;
import com.ims.repository.PaymentRepository;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<PaymentDtos.PaymentResponse> getPayments(
            String search, Long invoiceId, LocalDate fromDate, LocalDate toDate, int page, int size
    ) {
        Page<Payment> result = paymentRepository.searchPayments(
                search, invoiceId, fromDate, toDate,
                PageRequest.of(page, size, Sort.by("paymentDate").descending().and(Sort.by("id").descending()))
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toPaymentResponse).toList());
    }

    @Transactional(readOnly = true)
    public List<PaymentDtos.PaymentResponse> getPaymentsByInvoice(Long invoiceId) {
        return paymentRepository.findByInvoiceIdOrderByPaymentDateDescIdDesc(invoiceId)
                .stream()
                .map(mapper::toPaymentResponse)
                .toList();
    }

    @Transactional
    public PaymentDtos.PaymentResponse recordPayment(PaymentDtos.PaymentRequest req) {
        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be greater than zero");
        }

        // Lock invoice row to prevent concurrent overpayments
        Invoice invoice = invoiceRepository.findByIdForUpdate(req.invoiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + req.invoiceId()));

        if (invoice.getStatus() == InvoiceStatus.DRAFT) {
            throw new BadRequestException("Cannot record payment for a DRAFT invoice. Please issue/finalize the invoice first.");
        }
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Cannot record payment for a CANCELLED invoice.");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getBalanceAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("This invoice is already fully paid.");
        }
        if (amount.compareTo(invoice.getBalanceAmount()) > 0) {
            throw new BadRequestException(
                    "Payment amount (₹" + amount + ") exceeds the remaining balance (₹" + invoice.getBalanceAmount() + ")"
            );
        }

        User currentUser = securityUtils.getCurrentUserOrThrow();

        Payment payment = Payment.builder()
                .invoice(invoice)
                .paymentDate(req.paymentDate())
                .amount(amount)
                .paymentMethod(req.paymentMethod())
                .transactionReference(blankToNull(req.transactionReference()))
                .notes(blankToNull(req.notes()))
                .recordedBy(currentUser)
                .build();

        Payment saved = paymentRepository.save(payment);
        recalculateInvoicePaymentStatus(invoice);
        return mapper.toPaymentResponse(saved);
    }

    @Transactional
    public void deletePayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));

        Invoice invoice = invoiceRepository.findByIdForUpdate(payment.getInvoice().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        paymentRepository.delete(payment);
        paymentRepository.flush();
        recalculateInvoicePaymentStatus(invoice);
    }

    private void recalculateInvoicePaymentStatus(Invoice invoice) {
        BigDecimal totalPaid = paymentRepository.sumAmountByInvoiceId(invoice.getId())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal balance = invoice.getGrandTotal().subtract(totalPaid).setScale(2, RoundingMode.HALF_UP);
        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            balance = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        invoice.setPaidAmount(totalPaid);
        invoice.setBalanceAmount(balance);

        if (balance.compareTo(BigDecimal.ZERO) == 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        } else if (invoice.getDueDate().isBefore(LocalDate.now())) {
            invoice.setStatus(InvoiceStatus.OVERDUE);
        } else if (totalPaid.compareTo(BigDecimal.ZERO) > 0) {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        } else {
            invoice.setStatus(InvoiceStatus.UNPAID);
        }

        invoiceRepository.save(invoice);
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
