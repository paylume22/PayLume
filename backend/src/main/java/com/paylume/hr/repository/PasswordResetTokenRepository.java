package com.paylume.hr.repository;

import com.paylume.hr.entity.PasswordResetTokenEntity;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetTokenEntity, String> {
    List<PasswordResetTokenEntity> findAllByAccountIdAndUsedAtIsNull(String accountId);
    List<PasswordResetTokenEntity> findAllByAccountIdAndIdNotAndUsedAtIsNull(String accountId, String id);
    long countByAccountIdAndCreatedAtGreaterThanEqual(String accountId, OffsetDateTime cutoff);
    void deleteAllByAccountIdAndCreatedAtBefore(String accountId, OffsetDateTime cutoff);
    Optional<PasswordResetTokenEntity> findByTokenHash(String tokenHash);
    Optional<PasswordResetTokenEntity> findByIdAndTokenHash(String id, String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PasswordResetTokenEntity t where t.tokenHash = :hash")
    Optional<PasswordResetTokenEntity> findForUpdateByTokenHash(@Param("hash") String hash);
}
