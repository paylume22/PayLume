package com.paylume.hr.repository;

import com.paylume.hr.entity.AttendanceMonthEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface AttendanceMonthRepository extends JpaRepository<AttendanceMonthEntity, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AttendanceMonthEntity> findByCompanyIdAndPeriodYearAndPeriodMonth(String companyId, Integer year, Integer month);
}
