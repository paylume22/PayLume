package com.paylume.hr.repository;

import com.paylume.hr.entity.AccountEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<AccountEntity, String> {
    Optional<AccountEntity> findByEmailIgnoreCase(String email);
    Optional<AccountEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<AccountEntity> findFirstByCompanyIdAndRole(String companyId, String role);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from AccountEntity account where account.id = :id and account.companyId = :companyId")
    Optional<AccountEntity> lockByIdAndCompanyId(@Param("id") String id, @Param("companyId") String companyId);
    List<AccountEntity> findAllByCompanyId(String companyId);
    List<AccountEntity> findAllByCompanyIdOrderByNameAscIdAsc(String companyId);
}
