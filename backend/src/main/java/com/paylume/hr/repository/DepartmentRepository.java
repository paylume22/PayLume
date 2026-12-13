package com.paylume.hr.repository;

import com.paylume.hr.entity.DepartmentEntity;
import com.paylume.hr.persistence.JdbcRepository;
import java.util.Optional;

public interface DepartmentRepository extends JdbcRepository<DepartmentEntity> {
    Optional<DepartmentEntity> findByIdAndCompanyId(String id, String companyId);
}
