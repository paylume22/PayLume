package com.workharbor.hr.repository;

import com.workharbor.hr.entity.DepartmentEntity;
import com.workharbor.hr.persistence.JdbcRepository;
import java.util.Optional;

public interface DepartmentRepository extends JdbcRepository<DepartmentEntity> {
    Optional<DepartmentEntity> findByIdAndCompanyId(String id, String companyId);
}
