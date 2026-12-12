package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeeSalaryRevisionComponentEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeSalaryRevisionComponentRepository extends JpaRepository<EmployeeSalaryRevisionComponentEntity, String> {
    List<EmployeeSalaryRevisionComponentEntity> findAllByCompanyIdAndRevisionIdOrderByComponentTypeAscNameAsc(String companyId, String revisionId);
}
