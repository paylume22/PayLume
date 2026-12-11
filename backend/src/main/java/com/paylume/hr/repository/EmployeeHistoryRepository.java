package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeeHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeHistoryRepository extends JpaRepository<EmployeeHistoryEntity, String> {

}
