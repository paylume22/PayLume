package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.LeaveEncashmentSettingEntity;
import java.util.List;
import java.util.Optional;

public interface LeaveEncashmentSettingRepository extends JdbcRepository<LeaveEncashmentSettingEntity> {
    List<LeaveEncashmentSettingEntity> findAllByCompanyId(String companyId);
    Optional<LeaveEncashmentSettingEntity> findByCompanyIdAndLeaveTypeId(String companyId, String leaveTypeId);
}
