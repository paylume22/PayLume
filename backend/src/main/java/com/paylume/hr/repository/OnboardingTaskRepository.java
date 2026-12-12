package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.OnboardingTaskEntity;
import java.util.List;

public interface OnboardingTaskRepository extends JdbcRepository<OnboardingTaskEntity> {
    List<OnboardingTaskEntity> findAllByCompletedAtIsNullAndDueDateIsNotNullAndAssignedToIsNotNullOrderByDueDateAscIdAsc();
}
