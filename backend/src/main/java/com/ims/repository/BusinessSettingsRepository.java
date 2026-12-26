package com.ims.repository;

import com.ims.entity.BusinessSettings;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BusinessSettingsRepository extends JpaRepository<BusinessSettings, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT bs FROM BusinessSettings bs WHERE bs.id = :id")
    Optional<BusinessSettings> findByIdForUpdate(@Param("id") Long id);
}
