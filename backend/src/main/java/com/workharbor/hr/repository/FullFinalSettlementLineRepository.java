package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.FullFinalSettlementLineEntity;
import java.util.List;
import java.util.Optional;

public interface FullFinalSettlementLineRepository extends JdbcRepository<FullFinalSettlementLineEntity> {
    List<FullFinalSettlementLineEntity> findAllByCompanyIdAndSettlementIdOrderByCreatedAtAscIdAsc(String companyId, String settlementId);
    Optional<FullFinalSettlementLineEntity> findByIdAndCompanyIdAndSettlementId(String id, String companyId, String settlementId);
}
