package com.paylume.hr.repository;

import com.paylume.hr.entity.FullFinalSettlementLineEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FullFinalSettlementLineRepository extends JpaRepository<FullFinalSettlementLineEntity, String> {
    List<FullFinalSettlementLineEntity> findAllByCompanyIdAndSettlementIdOrderByCreatedAtAscIdAsc(String companyId, String settlementId);
    Optional<FullFinalSettlementLineEntity> findByIdAndCompanyIdAndSettlementId(String id, String companyId, String settlementId);
}
