package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.EmployeeProfileEntity;
import java.util.List;

public interface EmployeeProfileRepository extends JdbcRepository<EmployeeProfileEntity> {
    List<EmployeeProfileEntity> findAllByCompanyId(String companyId);
}
