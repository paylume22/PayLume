package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;
import com.paylume.hr.persistence.JdbcForUpdate;

import com.paylume.hr.entity.FullFinalSettlementEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FullFinalSettlementRepository extends JdbcRepository<FullFinalSettlementEntity> {
    List<FullFinalSettlementEntity> findAllByCompanyIdOrderByCreatedAtDesc(String companyId);
    List<FullFinalSettlementEntity> findAllByCompanyIdAndEmployeeIdAndStatusOrderByLastWorkingDayDesc(String companyId, String employeeId, String status);
    Optional<FullFinalSettlementEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<FullFinalSettlementEntity> findByIdAndCompanyIdAndEmployeeIdAndStatus(
            String id, String companyId, String employeeId, String status);
    @JdbcForUpdate
    Optional<FullFinalSettlementEntity> lockByIdAndCompanyId(String id, String companyId);
    Optional<FullFinalSettlementEntity> findByCompanyIdAndEmployeeIdAndLastWorkingDay(String companyId, String employeeId, LocalDate lastWorkingDay);
}
