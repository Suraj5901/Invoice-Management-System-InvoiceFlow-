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

    boolean existsByInvoiceNumber(String invoiceNumber);

    boolean existsByCustomerId(Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id")
    Optional<Invoice> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT i FROM Invoice i
            JOIN i.customer c
            WHERE (:status IS NULL OR i.status = :status)
              AND (:customerId IS NULL OR c.id = :customerId)
              AND (:fromDate IS NULL OR i.invoiceDate >= :fromDate)
              AND (:toDate IS NULL OR i.invoiceDate <= :toDate)
              AND (:search IS NULL OR :search = ''
                OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Invoice> searchInvoices(
            @Param("search") String search,
            @Param("status") InvoiceStatus status,
            @Param("customerId") Long customerId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer
            WHERE i.status NOT IN :excludedStatuses
              AND (:fromDate IS NULL OR i.invoiceDate >= :fromDate)
              AND (:toDate IS NULL OR i.invoiceDate <= :toDate)
            ORDER BY i.invoiceDate ASC, i.id ASC
            """)
    List<Invoice> findForSalesReport(
            @Param("excludedStatuses") Collection<InvoiceStatus> excludedStatuses,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer
            WHERE i.status IN :statuses
              AND i.balanceAmount > 0
            ORDER BY i.dueDate ASC, i.invoiceNumber ASC
            """)
    List<Invoice> findPendingInvoices(@Param("statuses") Collection<InvoiceStatus> statuses);

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.status IN (com.ims.entity.InvoiceStatus.UNPAID, com.ims.entity.InvoiceStatus.PARTIALLY_PAID)
              AND i.dueDate < :today
              AND i.balanceAmount > 0
            """)
    List<Invoice> findNewlyOverdue(@Param("today") LocalDate today);

    @Query("SELECT COALESCE(SUM(i.grandTotal), 0) FROM Invoice i WHERE i.status NOT IN :excluded")
    BigDecimal sumTotalSalesExcluding(@Param("excluded") Collection<InvoiceStatus> excluded);

    @Query("SELECT COALESCE(SUM(i.balanceAmount), 0) FROM Invoice i WHERE i.status IN :statuses")
    BigDecimal sumPendingAmount(@Param("statuses") Collection<InvoiceStatus> statuses);

    long countByStatus(InvoiceStatus status);

    List<Invoice> findTop6ByOrderByCreatedAtDesc();

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer
            LEFT JOIN FETCH i.items
            WHERE i.id = :id
            """)
    Optional<Invoice> findDetailById(@Param("id") Long id);
}
