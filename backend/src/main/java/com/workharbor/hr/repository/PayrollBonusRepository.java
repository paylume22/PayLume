package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.PayrollBonusEntity;
import java.util.List;
import java.util.Optional;

public interface PayrollBonusRepository extends JdbcRepository<PayrollBonusEntity> {
    List<PayrollBonusEntity> findAllByCompanyIdOrderByCreatedAtDesc(String companyId);
    List<PayrollBonusEntity> findAllByCompanyIdAndEmployeeIdAndPeriodYearAndPeriodMonthAndStatusOrderByCreatedAtAsc(
            String companyId, String employeeId, Integer periodYear, Integer periodMonth, String status);
    Optional<PayrollBonusEntity> findByIdAndCompanyId(String id, String companyId);
}
