package com.paylume.hr.repository;

import com.paylume.hr.entity.AttendanceEditHistoryEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceEditHistoryRepository extends JpaRepository<AttendanceEditHistoryEntity, String> {
    List<AttendanceEditHistoryEntity> findTop200ByCompanyIdAndWorkDateBetweenOrderByEditedAtDesc(String companyId, LocalDate start, LocalDate end);
}
