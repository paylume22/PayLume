package com.paylume.hr.repository;

import com.paylume.hr.entity.AccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<AccountEntity, String> {
    Optional<AccountEntity> findByEmailIgnoreCase(String email);
    Optional<AccountEntity> findByIdAndCompanyId(String id, String companyId);
    List<AccountEntity> findAllByCompanyId(String companyId);
    List<AccountEntity> findAllByCompanyIdOrderByNameAscIdAsc(String companyId);
}
