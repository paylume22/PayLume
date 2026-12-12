package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.AttendanceRecordEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends JdbcRepository<AttendanceRecordEntity> {
    List<AttendanceRecordEntity> findAllByCompanyIdAndWorkDateBetween(String companyId, LocalDate start, LocalDate end);
    List<AttendanceRecordEntity> findAllByCompanyIdAndEmployeeIdAndWorkDateBetween(String companyId, String employeeId, LocalDate start, LocalDate end);
    List<AttendanceRecordEntity> findAllByCompanyIdAndLeaveRequestId(String companyId, String leaveRequestId);
    Optional<AttendanceRecordEntity> findByCompanyIdAndEmployeeIdAndWorkDate(String companyId, String employeeId, LocalDate workDate);
}
