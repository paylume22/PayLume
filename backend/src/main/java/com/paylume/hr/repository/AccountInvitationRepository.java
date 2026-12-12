package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.AccountInvitationEntity;
import java.util.List;
import java.util.Optional;

public interface AccountInvitationRepository extends JdbcRepository<AccountInvitationEntity> {
    List<AccountInvitationEntity> findAllByCompanyIdOrderByStatusAscInvitedEmailAscIdAsc(String companyId);
    Optional<AccountInvitationEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<AccountInvitationEntity> findByCompanyIdAndAccountId(String companyId, String accountId);
    List<AccountInvitationEntity> findAllByAccountId(String accountId);
}
