package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;
import com.paylume.hr.persistence.JdbcForUpdate;

import com.paylume.hr.entity.CompanyLeaveSettingsEntity;
import java.util.Optional;

public interface CompanyLeaveSettingsRepository extends JdbcRepository<CompanyLeaveSettingsEntity> {
    @JdbcForUpdate
    Optional<CompanyLeaveSettingsEntity> findByCompanyId(String companyId);
}
