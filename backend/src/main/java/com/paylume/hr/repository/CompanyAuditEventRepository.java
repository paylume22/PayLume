package com.paylume.hr.repository;

import com.paylume.hr.entity.CompanyAuditEventEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyAuditEventRepository extends JpaRepository<CompanyAuditEventEntity, String> {
    List<CompanyAuditEventEntity> findTop100ByCompanyIdOrderByCreatedAtDescIdDesc(String companyId);
}
