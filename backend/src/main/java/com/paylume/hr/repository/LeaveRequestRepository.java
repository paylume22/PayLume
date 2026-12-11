package com.paylume.hr.repository;

import com.paylume.hr.entity.LeaveRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequestEntity, String> {

}
