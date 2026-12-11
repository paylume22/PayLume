package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeeProfileEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeProfileRepository extends JpaRepository<EmployeeProfileEntity, String> {
    List<EmployeeProfileEntity> findAllByCompanyId(String companyId);
}
