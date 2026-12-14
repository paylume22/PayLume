package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.AttendanceEditHistoryEntity;
import java.time.LocalDate;
import java.util.List;

public interface AttendanceEditHistoryRepository extends JdbcRepository<AttendanceEditHistoryEntity> {
    List<AttendanceEditHistoryEntity> findTop200ByCompanyIdAndWorkDateBetweenOrderByEditedAtDesc(String companyId, LocalDate start, LocalDate end);
    List<AttendanceEditHistoryEntity> findTop200ByCompanyIdAndEmployeeIdAndWorkDateBetweenOrderByEditedAtDesc(
            String companyId, String employeeId, LocalDate start, LocalDate end);
}
