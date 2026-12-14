package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;
import com.workharbor.hr.persistence.JdbcForUpdate;

import com.workharbor.hr.entity.LeaveRequestEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JdbcRepository<LeaveRequestEntity> {
    List<LeaveRequestEntity> findAllByCompanyIdAndEmployeeIdOrderByCreatedAtDescIdAsc(String companyId, String employeeId);
    List<LeaveRequestEntity> findAllByCompanyIdAndReviewerIdOrderByCreatedAtDescIdAsc(String companyId, String reviewerId);
    List<LeaveRequestEntity> findAllByCompanyIdAndEmployeeIdAndStatus(String companyId, String employeeId, String status);
    List<LeaveRequestEntity> findAllByCompanyIdAndReviewerIdAndStatus(String companyId, String reviewerId, String status);
    List<LeaveRequestEntity> findAllByCompanyIdAndEmployeeIdAndStatusInAndStartOnLessThanEqualAndEndOnGreaterThanEqual(
            String companyId, String employeeId, List<String> statuses, LocalDate endOn, LocalDate startOn);

    @JdbcForUpdate
    Optional<LeaveRequestEntity> findByIdAndCompanyIdAndReviewerId(String id, String companyId, String reviewerId);

    @JdbcForUpdate
    Optional<LeaveRequestEntity> findByIdAndCompanyIdAndEmployeeId(String id, String companyId, String employeeId);
}
