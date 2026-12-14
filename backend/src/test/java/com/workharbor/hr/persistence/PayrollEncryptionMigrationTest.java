package com.workharbor.hr.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.workharbor.hr.security.PayrollFieldEncryption;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

class PayrollEncryptionMigrationTest {
    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);

    @Test
    void falseLeavesPlaintextUntilActivationAndCannotDowngradeAnEncryptedDatabase() {
        var fixture = new Fixture();
        var disabled = new PayrollFieldEncryption(false, "");
        fixture.migration(disabled).initialize();
        assertEquals("0001234567", fixture.accountNumber());
        assertNull(fixture.marker());

        var enabled = new PayrollFieldEncryption(true, KEY);
        fixture.migration(enabled).initialize();
        String ciphertext = fixture.accountNumber();
        assertNotEquals("0001234567", ciphertext);
        assertEquals("0001234567", enabled.read(ciphertext, "employee_payroll_details", "account_number", "employee"));
        assertThrows(IllegalStateException.class, () -> enabled.read(ciphertext, "employee_payroll_details", "pan", "employee"));
        assertThrows(IllegalStateException.class, () -> enabled.read(ciphertext, "employee_payroll_details", "account_number", "another"));
        assertNotEquals(ciphertext, enabled.protect("0001234567", "employee_payroll_details", "account_number", "employee"));
        fixture.migration(enabled).initialize();
        assertEquals(ciphertext, fixture.accountNumber());

        byte[] wrongKey = new byte[32];
        wrongKey[0] = 1;
        assertThrows(IllegalStateException.class, () -> fixture.migration(
                new PayrollFieldEncryption(true, Base64.getEncoder().encodeToString(wrongKey))).initialize());
        assertThrows(IllegalStateException.class, () -> fixture.migration(disabled).initialize());
        assertEquals(ciphertext, fixture.accountNumber());
    }

    @Test
    void aFailedMigrationRollsBackEarlierChangesAndCanBeRetried() {
        var fixture = new Fixture();
        var migration = fixture.migration(new PayrollFieldEncryption(true, KEY));
        fixture.jdbc.sql("INSERT INTO payroll_settings (company_id, company_pan) VALUES ('company', 'ABCDE1234F')").update();
        fixture.jdbc.sql("ALTER TABLE payroll_settings ALTER COLUMN company_pan SET DATA TYPE VARCHAR(10)").update();
        assertThrows(org.springframework.dao.DataAccessException.class, migration::initialize);
        assertEquals("0001234567", fixture.accountNumber());
        assertNull(fixture.marker());
        fixture.jdbc.sql("ALTER TABLE payroll_settings ALTER COLUMN company_pan SET DATA TYPE VARCHAR(1024)").update();
        migration.initialize();
        assertNotEquals("0001234567", fixture.accountNumber());
    }

    private static final class Fixture {
        private final DriverManagerDataSource source = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1;NON_KEYWORDS=VALUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE", "sa", "");
        private final JdbcClient jdbc = JdbcClient.create(source);

        Fixture() {
            new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(source);
            jdbc.sql("INSERT INTO companies(id, name, created_on) VALUES ('company', 'Fixture', CURRENT_DATE)").update();
            jdbc.sql("""
                    INSERT INTO accounts(id, company_id, name, email, password_hash, role)
                    VALUES ('employee', 'company', 'Fixture', 'fixture@example.test', 'unused', 'COMPANY_ADMIN')
                    """).update();
            jdbc.sql("""
                    INSERT INTO employee_payroll_details(employee_id, company_id, account_number, pan)
                    VALUES ('employee', 'company', '0001234567', 'ABCDE1234F')
                    """).update();
        }

        PayrollEncryptionMigration migration(PayrollFieldEncryption encryption) {
            return new PayrollEncryptionMigration(jdbc, new TransactionTemplate(new DataSourceTransactionManager(source)),
                    new JdbcRepositoryFactory(jdbc, encryption), encryption);
        }

        String accountNumber() {
            return jdbc.sql("SELECT account_number FROM employee_payroll_details").query(String.class).single();
        }

        Object marker() {
            return jdbc.sql("SELECT key_check FROM payroll_encryption_state").query().singleRow().get("key_check");
        }
    }
}
