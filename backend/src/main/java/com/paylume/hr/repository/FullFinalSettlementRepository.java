package com.paylume.hr.repository;

import com.paylume.hr.entity.FullFinalSettlementEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FullFinalSettlementRepository extends JpaRepository<FullFinalSettlementEntity, String> {
    List<FullFinalSettlementEntity> findAllByCompanyIdOrderByCreatedAtDesc(String companyId);
    List<FullFinalSettlementEntity> findAllByCompanyIdAndEmployeeIdAndStatusOrderByLastWorkingDayDesc(String companyId, String employeeId, String status);
    Optional<FullFinalSettlementEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<FullFinalSettlementEntity> findByCompanyIdAndEmployeeIdAndLastWorkingDay(String companyId, String employeeId, LocalDate lastWorkingDay);
}
