package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.LeaveEncashmentSettingEntity;
import java.util.List;
import java.util.Optional;

public interface LeaveEncashmentSettingRepository extends JdbcRepository<LeaveEncashmentSettingEntity> {
    List<LeaveEncashmentSettingEntity> findAllByCompanyId(String companyId);
    Optional<LeaveEncashmentSettingEntity> findByCompanyIdAndLeaveTypeId(String companyId, String leaveTypeId);
}
