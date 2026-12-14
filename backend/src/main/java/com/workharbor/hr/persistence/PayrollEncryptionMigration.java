package com.workharbor.hr.persistence;

import static com.workharbor.hr.persistence.JdbcRepositoryFactory.quote;

import com.workharbor.hr.entity.EmployeePayrollDetailsChangeRequestEntity;
import com.workharbor.hr.entity.EmployeePayrollDetailsEntity;
import com.workharbor.hr.entity.PayrollSettingsEntity;
import com.workharbor.hr.security.PayrollFieldEncryption;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@DependsOnDatabaseInitialization
class PayrollEncryptionMigration {
    private static final Logger log = LoggerFactory.getLogger(PayrollEncryptionMigration.class);
    // Existing databases store this encrypted sentinel to verify the deployment key.
    private static final String KEY_CHECK = "paylume-payroll-encryption-v1";
    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;
    private final JdbcRepositoryFactory repositories;
    private final PayrollFieldEncryption encryption;

    PayrollEncryptionMigration(JdbcClient jdbc, TransactionTemplate transaction,
                               JdbcRepositoryFactory repositories, PayrollFieldEncryption encryption) {
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.repositories = repositories;
        this.encryption = encryption;
    }

    @PostConstruct
    void initialize() {
        Integer migrated = transaction.execute(status -> activateOrVerify());
        if (migrated != null) log.info("Payroll field encryption activated. Migrated {} stored values.", migrated);
    }

    private Integer activateOrVerify() {
        // The database marker serializes startup across replicas and commits with the encrypted values.
        String check = jdbc.sql("SELECT key_check FROM payroll_encryption_state WHERE id = 1 FOR UPDATE")
                .query((row, index) -> new KeyMarker(row.getString(1))).single().value();
        if (!encryption.enabled()) {
            if (check != null) throw new IllegalStateException("This database requires WORKHARBOR_PAYROLL_ENCRYPTION_ENABLED=true.");
            return null;
        }
        if (check != null) {
            verifyKey(check);
            return null;
        }

        List<JdbcRepositoryFactory.EncryptedTable> tables = repositories.encryptedTables(
                EmployeePayrollDetailsEntity.class, EmployeePayrollDetailsChangeRequestEntity.class, PayrollSettingsEntity.class);
        int migrated = 0;
        for (var table : tables) migrated += encryptTable(table);
        jdbc.sql("UPDATE payroll_encryption_state SET key_check = :check WHERE id = 1")
                .param("check", encryption.protect(KEY_CHECK, "payroll_encryption_state", "key_check", 1)).update();
        return migrated;
    }

    private void verifyKey(String check) {
        try {
            if (KEY_CHECK.equals(encryption.read(check, "payroll_encryption_state", "key_check", 1))) return;
        } catch (IllegalStateException invalid) {
            throw new IllegalStateException("WORKHARBOR_PAYROLL_ENCRYPTION_KEY does not match this database.", invalid);
        }
        throw new IllegalStateException("WORKHARBOR_PAYROLL_ENCRYPTION_KEY does not match this database.");
    }

    private int encryptTable(JdbcRepositoryFactory.EncryptedTable mapping) {
        String id = quote(mapping.id());
        String table = quote(mapping.table());
        List<String> fields = mapping.columns().stream().map(JdbcRepositoryFactory::quote).toList();
        String populated = fields.stream().map(field -> field + " IS NOT NULL").collect(Collectors.joining(" OR "));
        String select = "SELECT " + id + ", " + String.join(", ", fields) + " FROM " + table + " WHERE (" + populated + ")";
        String assignments = IntStream.range(0, fields.size())
                .mapToObj(index -> fields.get(index) + " = :field" + index).collect(Collectors.joining(", "));
        String update = "UPDATE " + table + " SET " + assignments + " WHERE " + id + " = :id";
        int changed = 0;
        String after = null;
        for (;;) {
            var query = jdbc.sql(select + (after == null ? "" : " AND " + id + " > :after")
                    + " ORDER BY " + id + " LIMIT 200 FOR UPDATE");
            if (after != null) query.param("after", after);
            var batch = query.query((row, index) -> {
                var values = new ArrayList<String>(fields.size());
                for (int field = 0; field < fields.size(); field++) values.add(row.getString(field + 2));
                return new LegacyRow(row.getString(1), values);
            }).list();
            if (batch.isEmpty()) return changed;
            for (var row : batch) {
                // Replace every sensitive field in this row at once, without rebinding plaintext in the update.
                var write = jdbc.sql(update).param("id", row.id());
                for (int field = 0; field < fields.size(); field++) {
                    String value = row.values().get(field);
                    write.param("field" + field, encryption.protect(value, mapping.table(), mapping.columns().get(field), row.id()));
                    if (value != null) changed++;
                }
                write.update();
            }
            after = batch.getLast().id();
        }
    }

    private record LegacyRow(String id, List<String> values) {}
    private record KeyMarker(String value) {}
}
