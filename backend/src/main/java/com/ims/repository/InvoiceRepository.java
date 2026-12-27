package com.ims.repository;

import com.ims.entity.Invoice;
import com.ims.entity.InvoiceStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    boolean existsByBusinessIdAndInvoiceNumber(Long businessId, String invoiceNumber);

    boolean existsByCustomerIdAndBusinessId(Long customerId, Long businessId);

    long countByBusinessId(Long businessId);

    long countByBusinessIdAndStatus(Long businessId, InvoiceStatus status);

    long countByBusinessIdAndCreatedById(Long businessId, Long createdById);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id AND i.business.id = :businessId")
    Optional<Invoice> findByIdAndBusinessIdForUpdate(@Param("id") Long id, @Param("businessId") Long businessId);

    @Query("""
            SELECT i FROM Invoice i
            JOIN i.business b
            JOIN i.customer c
            LEFT JOIN i.createdBy u
            WHERE (:businessId IS NULL OR b.id = :businessId)
              AND (:createdById IS NULL OR u.id = :createdById)
              AND (:status IS NULL OR i.status = :status)
              AND (:customerId IS NULL OR c.id = :customerId)
              AND (:fromDate IS NULL OR i.invoiceDate >= :fromDate)
              AND (:toDate IS NULL OR i.invoiceDate <= :toDate)
              AND (:paymentStatus IS NULL OR :paymentStatus = ''
                OR (:paymentStatus = 'PAID' AND i.balanceAmount <= 0 AND i.status <> com.ims.entity.InvoiceStatus.CANCELLED AND i.status <> com.ims.entity.InvoiceStatus.DRAFT)
                OR (:paymentStatus = 'PARTIAL' AND i.paidAmount > 0 AND i.balanceAmount > 0)
                OR (:paymentStatus = 'UNPAID' AND i.paidAmount <= 0 AND i.balanceAmount > 0 AND i.status <> com.ims.entity.InvoiceStatus.CANCELLED AND i.status <> com.ims.entity.InvoiceStatus.DRAFT))
              AND (:search IS NULL OR :search = ''
                OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(c.gstin, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Invoice> searchInvoices(
            @Param("businessId") Long businessId,
            @Param("createdById") Long createdById,
            @Param("search") String search,
            @Param("status") InvoiceStatus status,
            @Param("paymentStatus") String paymentStatus,
            @Param("customerId") Long customerId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer
            JOIN FETCH i.business
            WHERE i.business.id = :businessId
              AND i.status NOT IN :excludedStatuses
              AND (:fromDate IS NULL OR i.invoiceDate >= :fromDate)
              AND (:toDate IS NULL OR i.invoiceDate <= :toDate)
            ORDER BY i.invoiceDate ASC, i.id ASC
            """)
    List<Invoice> findForSalesReport(
            @Param("businessId") Long businessId,
            @Param("excludedStatuses") Collection<InvoiceStatus> excludedStatuses,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer
            WHERE i.business.id = :businessId
              AND i.status IN :statuses
              AND i.balanceAmount > 0
            ORDER BY i.dueDate ASC, i.invoiceNumber ASC
            """)
    List<Invoice> findPendingInvoices(
            @Param("businessId") Long businessId,
            @Param("statuses") Collection<InvoiceStatus> statuses
    );

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.status IN (com.ims.entity.InvoiceStatus.UNPAID, com.ims.entity.InvoiceStatus.PARTIALLY_PAID)
              AND i.dueDate < :today
              AND i.balanceAmount > 0
            """)
    List<Invoice> findNewlyOverdue(@Param("today") LocalDate today);

    @Query("SELECT COALESCE(SUM(i.grandTotal), 0) FROM Invoice i WHERE (:businessId IS NULL OR i.business.id = :businessId) AND i.status NOT IN :excluded")
    BigDecimal sumTotalSalesExcluding(@Param("businessId") Long businessId, @Param("excluded") Collection<InvoiceStatus> excluded);

    @Query("SELECT COALESCE(SUM(i.grandTotal), 0) FROM Invoice i WHERE i.business.id = :businessId AND i.status NOT IN :excluded AND i.invoiceDate >= :fromDate AND i.invoiceDate <= :toDate")
    BigDecimal sumSalesInRange(
            @Param("businessId") Long businessId,
            @Param("excluded") Collection<InvoiceStatus> excluded,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("SELECT COALESCE(SUM(i.balanceAmount), 0) FROM Invoice i WHERE (:businessId IS NULL OR i.business.id = :businessId) AND i.status IN :statuses")
    BigDecimal sumPendingAmount(@Param("businessId") Long businessId, @Param("statuses") Collection<InvoiceStatus> statuses);

    List<Invoice> findTop6ByBusinessIdOrderByCreatedAtDesc(Long businessId);

    List<Invoice> findTop6ByBusinessIdAndCreatedByIdOrderByCreatedAtDesc(Long businessId, Long createdById);

    List<Invoice> findTop6ByOrderByCreatedAtDesc();

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.business
            JOIN FETCH i.customer
            LEFT JOIN FETCH i.items
            LEFT JOIN FETCH i.createdBy
            WHERE i.id = :id AND i.business.id = :businessId
            """)
    Optional<Invoice> findDetailByIdAndBusinessId(@Param("id") Long id, @Param("businessId") Long businessId);

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.business
            JOIN FETCH i.customer
            LEFT JOIN FETCH i.items
            LEFT JOIN FETCH i.createdBy
            WHERE i.id = :id
            """)
    Optional<Invoice> findDetailById(@Param("id") Long id);
}
