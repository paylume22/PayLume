package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollRunEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollRunRepository extends JpaRepository<PayrollRunEntity, String> {
    boolean existsByCompanyIdAndPeriodYearAndPeriodMonth(String companyId, Integer periodYear, Integer periodMonth);
    List<PayrollRunEntity> findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDescRevisionDesc(String companyId);
    List<PayrollRunEntity> findAllByCompanyIdAndPeriodYearAndPeriodMonthOrderByRevisionDesc(String companyId, Integer year, Integer month);
    Optional<PayrollRunEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<PayrollRunEntity> findTopByCompanyIdAndPeriodYearAndPeriodMonthOrderByRevisionDesc(String companyId, Integer year, Integer month);
}
