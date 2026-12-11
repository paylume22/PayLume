package com.paylume.hr.repository;

import com.paylume.hr.entity.EmailVerificationToken;
import java.time.OffsetDateTime;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, String> {
    long countByAccountIdAndCreatedAtGreaterThanEqual(String accountId, OffsetDateTime cutoff);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update EmailVerificationToken t set t.usedAt = :now where t.accountId = :accountId and t.usedAt is null")
    int invalidateActiveTokens(@Param("accountId") String accountId, @Param("now") OffsetDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from EmailVerificationToken t where t.tokenHash = :tokenHash")
    Optional<EmailVerificationToken> findForUpdateByTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update EmailVerificationToken t set t.usedAt = :now where t.tokenHash = :tokenHash")
    int markUsedByTokenHash(@Param("tokenHash") String tokenHash, @Param("now") OffsetDateTime now);
}
