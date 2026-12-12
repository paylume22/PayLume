package com.paylume.hr.repository;

import com.paylume.hr.entity.LeaveEncashmentSettingEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveEncashmentSettingRepository extends JpaRepository<LeaveEncashmentSettingEntity, String> {
    List<LeaveEncashmentSettingEntity> findAllByCompanyId(String companyId);
    Optional<LeaveEncashmentSettingEntity> findByCompanyIdAndLeaveTypeId(String companyId, String leaveTypeId);
}
