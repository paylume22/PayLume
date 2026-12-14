package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.OnboardingTaskEntity;
import java.util.List;

public interface OnboardingTaskRepository extends JdbcRepository<OnboardingTaskEntity> {
    List<OnboardingTaskEntity> findAllByCompletedAtIsNullAndDueDateIsNotNullAndAssignedToIsNotNullOrderByDueDateAscIdAsc();
}
