package com.ims.repository;

import com.ims.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByIdAndBusinessId(Long id, Long businessId);

    boolean existsByBusinessIdAndProductCodeIgnoreCase(Long businessId, String productCode);

    boolean existsByBusinessIdAndProductCodeIgnoreCaseAndIdNot(Long businessId, String productCode, Long id);

    @Query("""
            SELECT p FROM Product p
            WHERE p.business.id = :businessId
              AND (:active IS NULL OR p.active = :active)
              AND (:gstRate IS NULL OR p.gstRate = :gstRate)
              AND (:search IS NULL OR :search = ''
                OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(p.productCode) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(p.hsnSacCode, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(p.description, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Product> searchProducts(
            @Param("businessId") Long businessId,
            @Param("search") String search,
            @Param("gstRate") BigDecimal gstRate,
            @Param("active") Boolean active,
            Pageable pageable
    );

    List<Product> findByBusinessIdAndActiveTrueOrderByNameAsc(Long businessId);
}
