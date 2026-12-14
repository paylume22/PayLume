package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;
import com.workharbor.hr.persistence.JdbcForUpdate;

import com.workharbor.hr.entity.PasswordResetTokenEntity;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JdbcRepository<PasswordResetTokenEntity> {
    List<PasswordResetTokenEntity> findAllByAccountIdAndUsedAtIsNull(String accountId);
    List<PasswordResetTokenEntity> findAllByAccountIdAndIdNotAndUsedAtIsNull(String accountId, String id);
    long countByAccountIdAndCreatedAtGreaterThanEqual(String accountId, OffsetDateTime cutoff);
    void deleteAllByAccountIdAndCreatedAtBefore(String accountId, OffsetDateTime cutoff);
    Optional<PasswordResetTokenEntity> findByTokenHash(String tokenHash);
    Optional<PasswordResetTokenEntity> findByIdAndTokenHash(String id, String tokenHash);

    @JdbcForUpdate
    Optional<PasswordResetTokenEntity> findForUpdateByTokenHash(String hash);
}
