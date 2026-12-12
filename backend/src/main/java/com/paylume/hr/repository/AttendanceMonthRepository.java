package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;
import com.paylume.hr.persistence.JdbcForUpdate;

import com.paylume.hr.entity.AttendanceMonthEntity;
import java.util.Optional;

public interface AttendanceMonthRepository extends JdbcRepository<AttendanceMonthEntity> {
    @JdbcForUpdate
    Optional<AttendanceMonthEntity> findByCompanyIdAndPeriodYearAndPeriodMonth(String companyId, Integer year, Integer month);
}
