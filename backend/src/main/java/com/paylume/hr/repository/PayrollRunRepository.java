package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollRunEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollRunRepository extends JpaRepository<PayrollRunEntity, String> {
    boolean existsByCompanyIdAndPeriodYearAndPeriodMonth(String companyId, Integer periodYear, Integer periodMonth);
    List<PayrollRunEntity> findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDesc(String companyId);
    Optional<PayrollRunEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<PayrollRunEntity> findByCompanyIdAndPeriodYearAndPeriodMonth(String companyId, Integer year, Integer month);
}
