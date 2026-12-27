package com.ims.repository;

import com.ims.entity.User;
import com.ims.entity.RoleName;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsernameIgnoreCase(String username);
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByIdAndBusinessId(Long id, Long businessId);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);
    long countByBusinessId(Long businessId);

@Query("""
    SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END
    FROM User u
    JOIN u.roles r
    WHERE r.name = :roleName
    """)
boolean existsByRoleName(@Param("roleName") RoleName roleName);

    @Query("""
            SELECT u FROM User u
            LEFT JOIN u.business b
            WHERE (:businessId IS NULL OR b.id = :businessId)
              AND (:search IS NULL OR :search = ''
                OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<User> searchUsers(
            @Param("businessId") Long businessId,
            @Param("search") String search,
            Pageable pageable
    );
}
