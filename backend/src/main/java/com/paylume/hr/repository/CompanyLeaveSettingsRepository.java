package com.paylume.hr.repository;

import com.paylume.hr.entity.CompanyLeaveSettingsEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface CompanyLeaveSettingsRepository extends JpaRepository<CompanyLeaveSettingsEntity, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CompanyLeaveSettingsEntity> findByCompanyId(String companyId);
}
