package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.CompanyAuditEventEntity;
import java.util.List;

public interface CompanyAuditEventRepository extends JdbcRepository<CompanyAuditEventEntity> {
    List<CompanyAuditEventEntity> findTop100ByCompanyIdOrderByCreatedAtDescIdDesc(String companyId);
}
