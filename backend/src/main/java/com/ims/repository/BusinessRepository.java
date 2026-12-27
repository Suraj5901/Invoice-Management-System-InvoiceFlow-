package com.ims.repository;

import com.ims.entity.Business;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BusinessRepository extends JpaRepository<Business, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Business b WHERE b.id = :id")
    Optional<Business> findByIdForUpdate(@Param("id") Long id);

    Optional<Business> findByGstinIgnoreCase(String gstin);

    boolean existsByGstinIgnoreCaseAndIdNot(String gstin, Long id);

    long countByActiveTrue();

    List<Business> findAllByOrderByNameAsc();

    @Query("""
            SELECT b FROM Business b
            WHERE (:active IS NULL OR b.active = :active)
              AND (:search IS NULL OR :search = ''
                OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(b.legalName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(b.gstin, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(b.city) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Business> searchBusinesses(
            @Param("search") String search,
            @Param("active") Boolean active,
            Pageable pageable
    );
}
