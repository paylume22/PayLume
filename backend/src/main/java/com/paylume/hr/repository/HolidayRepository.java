package com.paylume.hr.repository;

import com.paylume.hr.entity.HolidayEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface HolidayRepository extends JpaRepository<HolidayEntity, String> {
    List<HolidayEntity> findAllByCompanyIdAndHolidayOnBetween(String companyId, LocalDate start, LocalDate end);
    List<HolidayEntity> findAllByCompanyIdOrderByHolidayOnAscIdAsc(String companyId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<HolidayEntity> findByIdAndCompanyId(String id, String companyId);
}
