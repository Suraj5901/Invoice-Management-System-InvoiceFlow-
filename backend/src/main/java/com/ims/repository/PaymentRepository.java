package com.ims.repository;

import com.ims.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdAndBusinessId(Long id, Long businessId);

    List<Payment> findByInvoiceIdAndBusinessIdOrderByPaymentDateDescIdDesc(Long invoiceId, Long businessId);

    boolean existsByInvoiceIdAndBusinessId(Long invoiceId, Long businessId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.invoice.id = :invoiceId AND p.business.id = :businessId")
    BigDecimal sumAmountByInvoiceIdAndBusinessId(@Param("invoiceId") Long invoiceId, @Param("businessId") Long businessId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE (:businessId IS NULL OR p.business.id = :businessId)")
    BigDecimal sumTotalPayments(@Param("businessId") Long businessId);

    @Query("""
            SELECT p FROM Payment p
            JOIN p.invoice i
            JOIN i.customer c
            WHERE p.business.id = :businessId
              AND (:invoiceId IS NULL OR i.id = :invoiceId)
              AND (:fromDate IS NULL OR p.paymentDate >= :fromDate)
              AND (:toDate IS NULL OR p.paymentDate <= :toDate)
              AND (:search IS NULL OR :search = ''
                OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(p.transactionReference, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Payment> searchPayments(
            @Param("businessId") Long businessId,
            @Param("search") String search,
            @Param("invoiceId") Long invoiceId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable
    );
}
