package com.paylume.hr.repository;

import com.paylume.hr.entity.OnboardingTaskEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OnboardingTaskRepository extends JpaRepository<OnboardingTaskEntity, String> {
    List<OnboardingTaskEntity> findAllByCompletedAtIsNullAndDueDateIsNotNullAndAssignedToIsNotNullOrderByDueDateAscIdAsc();
}
