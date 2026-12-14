package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;
import com.workharbor.hr.persistence.JdbcForUpdate;

import com.workharbor.hr.entity.HolidayEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HolidayRepository extends JdbcRepository<HolidayEntity> {
    List<HolidayEntity> findAllByCompanyIdAndHolidayOnBetween(String companyId, LocalDate start, LocalDate end);
    List<HolidayEntity> findAllByCompanyIdOrderByHolidayOnAscIdAsc(String companyId);
    @JdbcForUpdate
    Optional<HolidayEntity> findByIdAndCompanyId(String id, String companyId);
}
