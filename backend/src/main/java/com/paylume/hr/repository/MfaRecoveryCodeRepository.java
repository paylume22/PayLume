package com.paylume.hr.repository;

import com.paylume.hr.entity.MfaRecoveryCode;
import java.time.OffsetDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MfaRecoveryCodeRepository extends JpaRepository<MfaRecoveryCode, String> {
    void deleteByAccountId(String accountId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE mfa_recovery_codes SET used_at = :usedAt WHERE account_id = :accountId AND code_hash = :codeHash AND used_at IS NULL", nativeQuery = true)
    int consumeUnusedCode(@Param("accountId") String accountId, @Param("codeHash") String codeHash,
            @Param("usedAt") OffsetDateTime usedAt);
}
