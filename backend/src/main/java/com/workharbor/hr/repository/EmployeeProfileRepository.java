package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.EmployeeProfileEntity;
import java.util.List;

public interface EmployeeProfileRepository extends JdbcRepository<EmployeeProfileEntity> {
    List<EmployeeProfileEntity> findAllByCompanyId(String companyId);
}
