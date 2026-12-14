package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;
import com.workharbor.hr.persistence.JdbcForUpdate;

import com.workharbor.hr.entity.AttendanceMonthEntity;
import java.util.Optional;

public interface AttendanceMonthRepository extends JdbcRepository<AttendanceMonthEntity> {
    @JdbcForUpdate
    Optional<AttendanceMonthEntity> findByCompanyIdAndPeriodYearAndPeriodMonth(String companyId, Integer year, Integer month);
}
