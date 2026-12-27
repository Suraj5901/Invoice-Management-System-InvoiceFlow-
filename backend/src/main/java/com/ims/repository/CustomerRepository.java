package com.ims.repository;

import com.ims.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByIdAndBusinessId(Long id, Long businessId);

    @Query("""
            SELECT c FROM Customer c
            WHERE c.business.id = :businessId
              AND (:active IS NULL OR c.active = :active)
              AND (:state IS NULL OR :state = '' OR LOWER(c.state) = LOWER(:state))
              AND (:search IS NULL OR :search = ''
                OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(c.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(c.mobile) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(c.city) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(c.gstin, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Customer> searchCustomers(
            @Param("businessId") Long businessId,
            @Param("search") String search,
            @Param("state") String state,
            @Param("active") Boolean active,
            Pageable pageable
    );

    List<Customer> findByBusinessIdAndActiveTrueOrderByNameAsc(Long businessId);

    long countByBusinessIdAndActiveTrue(Long businessId);
}
