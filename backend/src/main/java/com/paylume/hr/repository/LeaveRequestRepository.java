package com.paylume.hr.repository;

import com.paylume.hr.entity.LeaveRequestEntity;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequestEntity, String> {
    List<LeaveRequestEntity> findAllByCompanyIdAndEmployeeIdOrderByCreatedAtDescIdAsc(String companyId, String employeeId);
    List<LeaveRequestEntity> findAllByCompanyIdAndReviewerIdOrderByCreatedAtDescIdAsc(String companyId, String reviewerId);
    List<LeaveRequestEntity> findAllByCompanyIdAndEmployeeIdAndStatus(String companyId, String employeeId, String status);
    List<LeaveRequestEntity> findAllByCompanyIdAndReviewerIdAndStatus(String companyId, String reviewerId, String status);
    List<LeaveRequestEntity> findAllByCompanyIdAndEmployeeIdAndStatusInAndStartOnLessThanEqualAndEndOnGreaterThanEqual(
            String companyId, String employeeId, List<String> statuses, LocalDate endOn, LocalDate startOn);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LeaveRequestEntity> findByIdAndCompanyIdAndReviewerId(String id, String companyId, String reviewerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LeaveRequestEntity> findByIdAndCompanyIdAndEmployeeId(String id, String companyId, String employeeId);
}
