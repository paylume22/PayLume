package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollBonusEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollBonusRepository extends JpaRepository<PayrollBonusEntity, String> {
    List<PayrollBonusEntity> findAllByCompanyIdOrderByCreatedAtDesc(String companyId);
    List<PayrollBonusEntity> findAllByCompanyIdAndEmployeeIdAndPeriodYearAndPeriodMonthAndStatusOrderByCreatedAtAsc(
            String companyId, String employeeId, Integer periodYear, Integer periodMonth, String status);
    Optional<PayrollBonusEntity> findByIdAndCompanyId(String id, String companyId);
}
