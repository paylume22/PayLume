package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;
import com.workharbor.hr.persistence.JdbcForUpdate;

import com.workharbor.hr.entity.CompanyLeaveSettingsEntity;
import java.util.Optional;

public interface CompanyLeaveSettingsRepository extends JdbcRepository<CompanyLeaveSettingsEntity> {
    @JdbcForUpdate
    Optional<CompanyLeaveSettingsEntity> findByCompanyId(String companyId);
}
