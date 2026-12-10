package com.paylume.hr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "spring.mail.host=localhost",
        "spring.mail.port=2525",
        "app.mail.from=no-reply@paylume.test",
        "app.public-url=https://paylume.test",
        "app.mfa.encryption-key=integration-test-key-0123456789-abcdefghijklmnopqrstuvwxyz",
        "app.owner.email=",
        "app.owner.password="
})
@AutoConfigureMockMvc
class RegistrationAndSetupIntegrationTest {
    private static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();
    private static final Pattern LINK_TOKEN = Pattern.compile("\\?(?:verify|reset)=([A-Za-z0-9_-]+)");

    private static final TestDatabase TEST_DATABASE = TestDatabase.create();

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", TEST_DATABASE::applicationUrl);
        registry.add("spring.datasource.username", () -> TEST_DATABASE.username);
        registry.add("spring.datasource.password", () -> TEST_DATABASE.password);
    }

    @AfterAll
    static void removeIsolatedTestSchema() { TEST_DATABASE.dropSchema(TEST_DATABASE.schema); }

    @Autowired MockMvc mvc;
    @MockitoBean JavaMailSender mail;

    @Test
    void schemaSqlIsIdempotentAndPreservesExistingData() throws Exception {
        String schema = "schema_init_" + UUID.randomUUID().toString().replace("-", "");
        TEST_DATABASE.createSchema(schema);
        try (Connection connection = DriverManager.getConnection(TEST_DATABASE.urlForSchema(schema), TEST_DATABASE.username, TEST_DATABASE.password);
             Statement statement = connection.createStatement()) {
            statement.execute("SELECT 1");
        }

        DriverManagerDataSource isolatedDataSource = new DriverManagerDataSource();
        isolatedDataSource.setDriverClassName("org.postgresql.Driver");
        isolatedDataSource.setUrl(TEST_DATABASE.urlForSchema(schema));
        isolatedDataSource.setUsername(TEST_DATABASE.username);
        isolatedDataSource.setPassword(TEST_DATABASE.password);
        ResourceDatabasePopulator schemaScript = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
        DatabasePopulatorUtils.execute(schemaScript, isolatedDataSource);

        try (Connection connection = DriverManager.getConnection(TEST_DATABASE.urlForSchema(schema), TEST_DATABASE.username, TEST_DATABASE.password);
             Statement statement = connection.createStatement()) {
            statement.execute("INSERT INTO " + schema + ".companies (id, name, created_on) VALUES ('legacy-company', 'Legacy Company', CURRENT_DATE)");
        }

        DatabasePopulatorUtils.execute(schemaScript, isolatedDataSource);

        try (Connection connection = DriverManager.getConnection(TEST_DATABASE.urlForSchema(schema), TEST_DATABASE.username, TEST_DATABASE.password);
             Statement statement = connection.createStatement()) {
            try (ResultSet row = statement.executeQuery("SELECT name FROM " + schema + ".companies WHERE id = 'legacy-company'")) {
                assertTrue(row.next());
                assertEquals("Legacy Company", row.getString("name"));
            }
            try (ResultSet row = statement.executeQuery("SELECT COUNT(*) FROM " + schema + ".payroll_runs")) {
                assertTrue(row.next());
                assertEquals(0, row.getInt(1));
            }
        }
        TEST_DATABASE.dropSchema(schema);
    }

    private record TestDatabase(String url, String username, String password, String schema) {
        private static TestDatabase create() {
            String url = environment("PAYLUME_TEST_DATABASE_JDBC_URL", "DATABASE_JDBC_URL");
            String username = environment("PAYLUME_TEST_DATABASE_USER", "DATABASE_USER");
            String password = environment("PAYLUME_TEST_DATABASE_PASSWORD", "DATABASE_PASSWORD");
            String schema = "paylume_test_" + UUID.randomUUID().toString().replace("-", "");
            TestDatabase database = new TestDatabase(url, username, password, schema);
            database.createSchema(schema);
            return database;
        }

        private static String environment(String preferred, String fallback) {
            String value = System.getenv(preferred);
            if (value == null || value.isBlank()) value = System.getenv(fallback);
            if (value == null || value.isBlank()) throw new IllegalStateException(
                    "Set " + preferred + " (and its matching user/password variables) to the Neon development database for PostgreSQL tests.");
            return value;
        }

        String applicationUrl() { return urlForSchema(schema); }

        String urlForSchema(String targetSchema) {
            return url + (url.contains("?") ? "&" : "?") + "currentSchema=" + targetSchema;
        }

        void createSchema(String targetSchema) {
            try (Connection connection = DriverManager.getConnection(url, username, password);
                 Statement statement = connection.createStatement()) {
                statement.execute("CREATE SCHEMA " + targetSchema);
            } catch (SQLException failure) {
                throw new IllegalStateException("Could not create the isolated PostgreSQL test schema.", failure);
            }
        }

        void dropSchema(String targetSchema) {
            try (Connection connection = DriverManager.getConnection(url, username, password);
                 Statement statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS " + targetSchema + " CASCADE");
            } catch (SQLException failure) {
                throw new IllegalStateException("Could not remove the isolated PostgreSQL test schema.", failure);
            }
        }
    }

    @Test
    void registrationVerificationMfaSetupInvitationsAndManagerAuthorizationWorkTogether() throws Exception {
        String ownerEmail = "owner@paylume.test";
        String ownerPassword = "CompanyOwnerPassword-123";

        mvc.perform(post("/api/registration/check").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegistrationCheck("Northwind Studio", ownerEmail))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicateName").value(false));

        MvcResult registered = mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new Registration("Northwind Studio", "Ari Owner", ownerEmail,
                                ownerPassword, ownerPassword, true, true))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.verificationEmailSent").value(true)).andReturn();
        assertNotNull(registered.getResponse().getContentAsString());
        List<SimpleMailMessage> delivered = new ArrayList<>();
        org.mockito.ArgumentCaptor<SimpleMailMessage> mailCapture = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(mailCapture.capture());
        delivered.add(mailCapture.getValue());

        String ownerVerificationToken = tokenFrom(delivered.get(0).getText());
        mvc.perform(post("/api/email/verification/confirm").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new TokenBody(ownerVerificationToken))))
                .andExpect(status().isNoContent());

        MockHttpSession ownerSession = login(ownerEmail, ownerPassword);
        mvc.perform(get("/api/me").session(ownerSession)).andExpect(status().is(428));
        mvc.perform(get("/api/mfa/status").session(ownerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mfaRequired").value(true))
                .andExpect(jsonPath("$.verified").value(false));
        String ownerSecret = beginMfa(ownerSession);
        String[] ownerRecovery = confirmMfa(ownerEmail, ownerSession, ownerSecret);
        assertEquals(10, ownerRecovery.length);
        assertTrue(ownerRecovery[0].matches("[A-Z0-9]{12}"));
        mvc.perform(get("/api/me").session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("COMPANY_ADMIN"));

        mvc.perform(patch("/api/company-setup/progress").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"step\":2}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/company-profile").session(ownerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$.setupStep").value(2));

        mvc.perform(post("/api/registration/check").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegistrationCheck("Northwind Studio", "another@paylume.test"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicateName").value(true))
                .andExpect(jsonPath("$.matchingDomain").value(true));
        mvc.perform(post("/api/registration/check").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegistrationCheck("Different Workspace", "someone@paylume.test"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicateName").value(false))
                .andExpect(jsonPath("$.matchingDomain").value(true));
        mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new Registration("Northwind Studio", "Different Owner", "other@elsewhere.test",
                                "AnotherPassword-1234", "AnotherPassword-1234", true, true))))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/people").session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new NewPerson("Morgan Manager", "manager@paylume.test", "MANAGER"))))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/invitations").session(ownerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("PENDING"));

        mvc.perform(post("/api/invitations/" + invitationId(ownerSession) + "/resend").session(ownerSession).with(csrf()))
                .andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string("true"));
        verify(mail, atLeast(3)).send(mailCapture.capture());
        delivered = mailCapture.getAllValues();
        String managerSetupToken = tokenFrom(delivered.get(delivered.size() - 1).getText());

        mvc.perform(post("/api/password/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordReset(managerSetupToken, "ManagerAccountPassword-123"))))
                .andExpect(status().isNoContent());
        MockHttpSession managerSession = login("manager@paylume.test", "ManagerAccountPassword-123");
        String managerSecret = beginMfa(managerSession);
        confirmMfa("manager@paylume.test", managerSession, managerSecret);
        mvc.perform(get("/api/invitations").session(managerSession)).andExpect(status().isForbidden());

        mvc.perform(post("/api/people").session(managerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new NewPerson("Taylor Employee", "employee@paylume.test", "EMPLOYEE", null, java.time.LocalDate.of(2026, 1, 5), "Analyst", "Operations", null, null, null))))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/people").session(managerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("employee@paylume.test"));
        mvc.perform(post("/api/people").session(managerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new NewPerson("Unauthorized Manager", "other-manager@paylume.test", "MANAGER"))))
                .andExpect(status().isForbidden());

        JsonNode ownerPeople = JSON.readTree(mvc.perform(get("/api/people").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String managerId = findAccount(ownerPeople, "manager@paylume.test");
        String employeeId = findAccount(ownerPeople, "employee@paylume.test");
        java.time.LocalDate today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        String profile = "{\"employmentType\":\"FULL_TIME\",\"salaryAmount\":40000,\"salaryCurrency\":\"INR\",\"payFrequency\":\"MONTHLY\"}";
        mvc.perform(patch("/api/people/" + managerId + "/profile").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(profile))
                .andExpect(status().isNoContent());
        String employeeProfile = "{\"employmentType\":\"FULL_TIME\",\"salaryAmount\":30000,\"salaryCurrency\":\"INR\",\"payFrequency\":\"MONTHLY\"}";
        mvc.perform(patch("/api/people/" + employeeId + "/profile").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(employeeProfile))
                .andExpect(status().isNoContent());
        mvc.perform(patch("/api/people/" + employeeId + "/lifecycle").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\",\"effectiveDate\":\"" + today + "\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/payroll/settings").session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.stateCode").value("KA"))
                .andExpect(jsonPath("$.ptSalaryThreshold").value(25000));
        mvc.perform(get("/api/payroll/runs").session(managerSession)).andExpect(status().isForbidden());
        mvc.perform(put("/api/people/" + employeeId + "/attendance").session(managerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"workDate\":\"" + today + "\",\"status\":\"HALF_DAY\",\"note\":\"Worked half day\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("HALF_DAY"));
        mvc.perform(get("/api/attendance").session(managerSession).param("year", String.valueOf(today.getYear()))
                        .param("month", String.valueOf(today.getMonthValue())))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].employeeId").value(employeeId));
        mvc.perform(post("/api/people/" + employeeId + "/pay-components").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Transport allowance\",\"componentType\":\"EARNING\",\"monthlyAmount\":1000}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/people/" + employeeId + "/pay-components").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Monthly recovery\",\"componentType\":\"EMPLOYEE_DEDUCTION\",\"monthlyAmount\":100}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/payroll/settings").session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"legalName\":\"Northwind Studio Pvt Ltd\",\"stateCode\":\"KA\",\"currency\":\"INR\",\"lopDayDivisor\":30,\"ptEnabled\":true,\"ptSalaryThreshold\":25000,\"ptMonthlyAmount\":200,\"ptFebruaryAmount\":300,\"lwfEnabled\":true,\"lwfEmployeeAmount\":50,\"lwfEmployerAmount\":100,\"lwfDeductionMonth\":" + today.getMonthValue() + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.lwfEnabled").value(true));

        MvcResult draftResult = mvc.perform(post("/api/payroll/runs").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"year\":" + today.getYear() + ",\"month\":" + today.getMonthValue() + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.employeeCount").value(2)).andReturn();
        String runId = JSON.readTree(draftResult.getResponse().getContentAsString()).get("id").asText();
        JsonNode payrollRows = JSON.readTree(mvc.perform(get("/api/payroll/runs/" + runId + "/items").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String employeeItemId = findAccount(payrollRows, "employee@paylume.test");
        mvc.perform(patch("/api/payroll/runs/" + runId + "/items/" + employeeId).session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variableEarnings\":500,\"lopDays\":0.5,\"taxWithheld\":200,\"otherDeductions\":50,\"notes\":\"Reviewed\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.grossPay").value(31500))
                .andExpect(jsonPath("$.professionalTax").value(today.getMonthValue() == 2 ? 300 : 200))
                .andExpect(jsonPath("$.lwfEmployee").value(50))
                .andExpect(jsonPath("$.netPay").value(today.getMonthValue() == 2 ? 30275 : 30375));

        mvc.perform(post("/api/payroll/runs/" + runId + "/approve").session(ownerSession).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(get("/api/payroll/payslips/" + employeeItemId).session(ownerSession)).andExpect(status().isNotFound());
        JsonNode invitations = JSON.readTree(mvc.perform(get("/api/invitations").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String employeeInvitationId = findAccount(invitations, "employee@paylume.test");
        mvc.perform(post("/api/invitations/" + employeeInvitationId + "/resend").session(ownerSession).with(csrf()))
                .andExpect(status().isOk());
        verify(mail, atLeast(5)).send(mailCapture.capture());
        delivered = mailCapture.getAllValues();
        String employeeSetupToken = tokenFrom(delivered.get(delivered.size() - 1).getText());
        mvc.perform(post("/api/password/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordReset(employeeSetupToken, "EmployeeAccountPassword-123"))))
                .andExpect(status().isNoContent());
        MockHttpSession employeeSession = login("employee@paylume.test", "EmployeeAccountPassword-123");
        mvc.perform(post("/api/payroll/runs/" + runId + "/paid").session(ownerSession).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(get("/api/payroll/my-payslips").session(employeeSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].netPay").value(today.getMonthValue() == 2 ? 30275 : 30375));
        mvc.perform(get("/api/payroll/payslips/" + employeeItemId).session(employeeSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$.legalName").value("Northwind Studio Pvt Ltd"))
                .andExpect(jsonPath("$.baseSalary").value(30000))
                .andExpect(jsonPath("$.recurringEarnings").value(1000))
                .andExpect(jsonPath("$.recurringDeductions").value(100))
                .andExpect(jsonPath("$.employerContributions").value(100))
                .andExpect(jsonPath("$.professionalTax").value(today.getMonthValue() == 2 ? 300 : 200))
                .andExpect(jsonPath("$.lwfEmployee").value(50))
                .andExpect(jsonPath("$.lopDays").value(0.5))
                .andExpect(jsonPath("$.lopDeduction").value(525))
                .andExpect(jsonPath("$.netPay").value(today.getMonthValue() == 2 ? 30275 : 30375));
        JsonNode legacyPayslip = JSON.readTree(mvc.perform(get("/api/payroll/payslips/" + employeeItemId).session(employeeSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        Set<String> legacyFields = new HashSet<>();
        legacyPayslip.fieldNames().forEachRemaining(legacyFields::add);
        assertEquals(Set.of("id", "employeeId", "employeeName", "workEmail", "companyName", "legalName", "currency",
                "periodYear", "periodMonth", "baseSalary", "recurringEarnings", "variableEarnings", "grossPay", "lopDays",
                "lopDeduction", "professionalTax", "lwfEmployee", "recurringDeductions", "taxWithheld", "otherDeductions",
                "netPay", "employerContributions", "paidAt"), legacyFields);
        String managerItemId = findAccount(payrollRows, "manager@paylume.test");
        mvc.perform(get("/api/payroll/payslips/" + managerItemId).session(employeeSession)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payroll/runs").session(employeeSession)).andExpect(status().isForbidden());

        mvc.perform(post("/api/leave-policies").session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leaveTypeId\":\"ANNUAL\",\"annualAllowance\":24,\"monthlyAccrual\":2,\"carryoverLimit\":0,\"effectiveOn\":\"" + today.withDayOfYear(1) + "\"}"))
                .andExpect(status().isNoContent());
        java.time.LocalDate leaveStart = today.minusDays(3);
        java.time.LocalDate leaveEnd = today.minusDays(2);
        mvc.perform(post("/api/leave").session(employeeSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"ANNUAL\",\"start\":\"" + leaveStart + "\",\"end\":\"" + leaveEnd + "\"}"))
                .andExpect(status().isCreated());
        JsonNode pending = JSON.readTree(mvc.perform(get("/api/reviews").session(managerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String leaveId = pending.get(0).get("id").asText();
        mvc.perform(patch("/api/reviews/" + leaveId).session(managerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"note\":\"Approved for baseline test\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/employee-balances").session(employeeSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].used").value(2));
        mvc.perform(get("/api/attendance").session(ownerSession).param("year", String.valueOf(today.getYear()))
                        .param("month", String.valueOf(today.getMonthValue())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void companyOwnersCannotReadOrChangeAnotherCompanysPayrollOrEmployeeData() throws Exception {
        String ownerAEmail = "owner@isolation-a.test";
        String ownerBEmail = "owner@isolation-b.test";
        String ownerPassword = "CompanyOwnerPassword-123";
        mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new Registration("Isolation Workspace A", "Owner A", ownerAEmail,
                                ownerPassword, ownerPassword, true, true))))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new Registration("Isolation Workspace B", "Owner B", ownerBEmail,
                                ownerPassword, ownerPassword, true, true))))
                .andExpect(status().isCreated());
        org.mockito.ArgumentCaptor<SimpleMailMessage> registrations = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, atLeast(2)).send(registrations.capture());
        List<SimpleMailMessage> messages = registrations.getAllValues();
        mvc.perform(post("/api/email/verification/confirm").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new TokenBody(tokenFrom(messages.get(0).getText())))))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/email/verification/confirm").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new TokenBody(tokenFrom(messages.get(messages.size() - 1).getText())))))
                .andExpect(status().isNoContent());
        MockHttpSession ownerASession = login(ownerAEmail, ownerPassword);
        MockHttpSession ownerBSession = login(ownerBEmail, ownerPassword);
        confirmMfa(ownerAEmail, ownerASession, beginMfa(ownerASession));
        confirmMfa(ownerBEmail, ownerBSession, beginMfa(ownerBSession));

        java.time.LocalDate today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        mvc.perform(post("/api/people").session(ownerBSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new NewPerson("Workspace B Employee", "employee@isolation-b.test", "EMPLOYEE", null,
                                today.minusDays(30), "Analyst", "Operations", null, null, null))))
                .andExpect(status().isCreated());
        JsonNode workspaceBPeople = JSON.readTree(mvc.perform(get("/api/people").session(ownerBSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String workspaceBEmployeeId = findAccount(workspaceBPeople, "employee@isolation-b.test");
        mvc.perform(patch("/api/people/" + workspaceBEmployeeId + "/lifecycle").session(ownerBSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\",\"effectiveDate\":\"" + today + "\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(patch("/api/people/" + workspaceBEmployeeId + "/profile").session(ownerBSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employmentType\":\"FULL_TIME\",\"salaryAmount\":18000,\"salaryCurrency\":\"INR\",\"payFrequency\":\"MONTHLY\"}"))
                .andExpect(status().isNoContent());
        MvcResult workspaceBRun = mvc.perform(post("/api/payroll/runs").session(ownerBSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":" + today.getYear() + ",\"month\":" + today.getMonthValue() + "}"))
                .andExpect(status().isCreated()).andReturn();
        String workspaceBRunId = JSON.readTree(workspaceBRun.getResponse().getContentAsString()).get("id").asText();
        mvc.perform(post("/api/payroll/runs/" + workspaceBRunId + "/approve").session(ownerBSession).with(csrf()))
                .andExpect(status().isOk());
        mvc.perform(post("/api/payroll/runs/" + workspaceBRunId + "/paid").session(ownerBSession).with(csrf()))
                .andExpect(status().isOk());
        JsonNode workspaceBItems = JSON.readTree(mvc.perform(get("/api/payroll/runs/" + workspaceBRunId + "/items").session(ownerBSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String workspaceBItemId = workspaceBItems.get(0).get("id").asText();

        mvc.perform(get("/api/people").session(ownerASession))
                .andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("employee@isolation-b.test"))));
        mvc.perform(get("/api/people/" + workspaceBEmployeeId + "/profile").session(ownerASession)).andExpect(status().isNotFound());
        mvc.perform(patch("/api/people/" + workspaceBEmployeeId + "/profile").session(ownerASession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employmentType\":\"FULL_TIME\",\"salaryAmount\":1,\"salaryCurrency\":\"INR\",\"payFrequency\":\"MONTHLY\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/people/" + workspaceBEmployeeId + "/attendance").session(ownerASession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workDate\":\"" + today + "\",\"status\":\"ABSENT\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/people/" + workspaceBEmployeeId + "/pay-components").session(ownerASession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Foreign component\",\"componentType\":\"EARNING\",\"monthlyAmount\":1}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/payroll/runs").session(ownerASession)).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().json("[]"));
        mvc.perform(get("/api/payroll/runs/" + workspaceBRunId + "/items").session(ownerASession)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payroll/payslips/" + workspaceBItemId).session(ownerASession)).andExpect(status().isNotFound());
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/login").with(csrf()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("email", email).param("password", password))
                .andExpect(status().isNoContent()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private String beginMfa(MockHttpSession session) throws Exception {
        MvcResult result = mvc.perform(post("/api/mfa/enroll").session(session).with(csrf()))
                .andExpect(status().isOk()).andReturn();
        return JSON.readTree(result.getResponse().getContentAsString()).get("secret").asText();
    }

    private String[] confirmMfa(String email, MockHttpSession session, String secret) throws Exception {
        JsonNode response = JSON.readTree(mvc.perform(post("/api/mfa/confirm").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json(new Code(totp(secret)))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        return JSON.convertValue(response, String[].class);
    }

    private String invitationId(MockHttpSession session) throws Exception {
        JsonNode rows = JSON.readTree(mvc.perform(get("/api/invitations").session(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        return rows.get(0).get("id").asText();
    }

    private String findAccount(JsonNode rows, String email) {
        for (JsonNode row : rows) {
            if (email.equalsIgnoreCase(row.path("email").asText())) return row.path("id").asText();
            if (email.equalsIgnoreCase(row.path("workEmail").asText())) return row.path("id").asText();
        }
        throw new AssertionError("No account row found for " + email);
    }

    private String tokenFrom(String message) {
        Matcher matcher = LINK_TOKEN.matcher(message);
        assertTrue(matcher.find(), "Expected a one-time token in the mocked email.");
        return matcher.group(1);
    }

    private String totp(String secret) throws Exception {
        byte[] key = decodeBase32(secret);
        long step = Instant.now().getEpochSecond() / 30;
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(key, "HmacSHA1"));
        byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
        int offset = hash[hash.length - 1] & 0x0f;
        int binary = ((hash[offset] & 0x7f) << 24) | ((hash[offset + 1] & 0xff) << 16)
                | ((hash[offset + 2] & 0xff) << 8) | (hash[offset + 3] & 0xff);
        return String.format("%06d", binary % 1_000_000);
    }

    private byte[] decodeBase32(String value) {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        ByteBuffer output = ByteBuffer.allocate(value.length() * 5 / 8);
        int buffer = 0, bits = 0;
        for (char symbol : value.toCharArray()) {
            buffer = (buffer << 5) | alphabet.indexOf(symbol); bits += 5;
            if (bits >= 8) { output.put((byte) (buffer >> (bits - 8))); bits -= 8; }
        }
        return java.util.Arrays.copyOf(output.array(), output.position());
    }

    private String json(Object value) throws Exception { return JSON.writeValueAsString(value); }
    private record RegistrationCheck(String company, String email) {}
    private record Registration(String company, String name, String email, String password, String passwordConfirmation,
                                boolean termsAccepted, boolean privacyAccepted) {}
    private record TokenBody(String token) {}
    private record NewPerson(String name, String email, String role, String managerId,
                             java.time.LocalDate startDate, String jobTitle, String department,
                             String departmentId, String teamId, String locationId) {
        private NewPerson(String name, String email, String role) {
            this(name, email, role, null, null, null, null, null, null, null);
        }
    }
    private record Code(String code) {}
    private record PasswordReset(String token, String replacement) {}
}
