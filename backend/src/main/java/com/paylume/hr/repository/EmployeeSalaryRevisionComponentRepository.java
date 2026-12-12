package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.EmployeeSalaryRevisionComponentEntity;
import java.util.List;

public interface EmployeeSalaryRevisionComponentRepository extends JdbcRepository<EmployeeSalaryRevisionComponentEntity> {
    List<EmployeeSalaryRevisionComponentEntity> findAllByCompanyIdAndRevisionIdOrderByComponentTypeAscNameAsc(String companyId, String revisionId);
}
