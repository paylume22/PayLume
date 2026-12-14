package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.CompanyAuditEventEntity;
import java.util.List;

public interface CompanyAuditEventRepository extends JdbcRepository<CompanyAuditEventEntity> {
    List<CompanyAuditEventEntity> findTop100ByCompanyIdOrderByCreatedAtDescIdDesc(String companyId);
}
