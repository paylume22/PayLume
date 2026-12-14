package com.workharbor.hr.repository;

import com.workharbor.hr.entity.RecruitmentCandidateEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface RecruitmentCandidateRepository extends JpaRepository<RecruitmentCandidateEntity, String> {
    List<RecruitmentCandidateEntity> findAllByCompanyIdOrderByCreatedAtDescIdDesc(String companyId);

    // Serialize changes to the same candidate through the end of the service transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RecruitmentCandidateEntity> findByIdAndCompanyId(String id, String companyId);
}
