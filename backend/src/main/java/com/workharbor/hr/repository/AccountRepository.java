package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;
import com.workharbor.hr.persistence.JdbcForUpdate;

import com.workharbor.hr.entity.AccountEntity;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JdbcRepository<AccountEntity> {
    Optional<AccountEntity> findByEmailIgnoreCase(String email);
    Optional<AccountEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<AccountEntity> findFirstByCompanyIdAndRole(String companyId, String role);
    @JdbcForUpdate
    Optional<AccountEntity> lockByIdAndCompanyId(String id, String companyId);
    List<AccountEntity> findAllByCompanyId(String companyId);
    List<AccountEntity> findAllByCompanyIdOrderByNameAscIdAsc(String companyId);
}
