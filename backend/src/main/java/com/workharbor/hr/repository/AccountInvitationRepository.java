package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.AccountInvitationEntity;
import java.util.List;
import java.util.Optional;

public interface AccountInvitationRepository extends JdbcRepository<AccountInvitationEntity> {
    List<AccountInvitationEntity> findAllByCompanyIdOrderByStatusAscInvitedEmailAscIdAsc(String companyId);
    Optional<AccountInvitationEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<AccountInvitationEntity> findByCompanyIdAndAccountId(String companyId, String accountId);
    List<AccountInvitationEntity> findAllByAccountId(String accountId);
}
