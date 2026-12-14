package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.EmployeeSalaryRevisionComponentEntity;
import java.util.List;

public interface EmployeeSalaryRevisionComponentRepository extends JdbcRepository<EmployeeSalaryRevisionComponentEntity> {
    List<EmployeeSalaryRevisionComponentEntity> findAllByCompanyIdAndRevisionIdOrderByComponentTypeAscNameAsc(String companyId, String revisionId);
}
