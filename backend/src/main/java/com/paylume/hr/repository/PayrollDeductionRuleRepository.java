package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollDeductionRuleEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollDeductionRuleRepository extends JpaRepository<PayrollDeductionRuleEntity, String> {
    List<PayrollDeductionRuleEntity> findAllByCompanyIdOrderByCreatedAtDesc(String companyId);
    List<PayrollDeductionRuleEntity> findAllByCompanyIdAndActiveTrue(String companyId);
    List<PayrollDeductionRuleEntity> findAllByCompanyIdAndNameIgnoreCaseAndActiveTrue(String companyId, String name);
    Optional<PayrollDeductionRuleEntity> findByIdAndCompanyId(String id, String companyId);
}
