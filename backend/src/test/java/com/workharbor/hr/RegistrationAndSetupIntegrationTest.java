package com.workharbor.hr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.workharbor.hr.repository.EmployeePayrollDetailsRepository;
import com.workharbor.hr.repository.EmployeePayrollDetailsChangeRequestRepository;
import com.workharbor.hr.repository.PayrollSettingsRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(properties = {
        "app.owner.email=",
        "app.owner.password=",
        "app.security.jwt.enabled=true",
        "app.security.jwt.secret=QUFBQUFBQUFBQUFBQUFBQUFBQUFBQUFBQUFBQUFBQUE=",
        "app.security.payroll-encryption.enabled=true",
        "app.security.payroll-encryption.key=QkJCQkJCQkJCQkJCQkJCQkJCQkJCQkJCQkJCQkJCQkI="
})
@AutoConfigureMockMvc
class RegistrationAndSetupIntegrationTest {
    private static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();
    private static final Pattern LINK_TOKEN = Pattern.compile("\\?reset=([A-Za-z0-9_-]+)");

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
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping routes;
    @Autowired JwtEncoder jwtEncoder;
    @Autowired JwtDecoder jwtDecoder;
    @Autowired JdbcClient jdbc;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired EmployeePayrollDetailsRepository employeeBankDetails;
    @Autowired EmployeePayrollDetailsChangeRequestRepository employeeBankRequests;
    @Autowired PayrollSettingsRepository payrollSettingsRepository;

    @Test
    void startupMigratesExistingPayrollFieldsInPostgres() {
        var legacy = employeeBankDetails.findById("legacy-payroll-user").orElseThrow();
        assertEquals("Legacy Employee", legacy.getAccountHolderName());
        assertEquals("Legacy Branch", legacy.getBankName());
        assertEquals("00012345", legacy.getAccountNumber());
        assertEquals("TEST0001234", legacy.getIfsc());
        assertEquals("ABCDE1234F", legacy.getPan());
        assertEquals("00023456", employeeBankRequests.findById("legacy-request").orElseThrow().getAccountNumber());
        assertEquals("ABCCD2345E", payrollSettingsRepository.findById("legacy-payroll-company").orElseThrow().getCompanyPan());
        var stored = jdbc.sql("""
                SELECT account_holder_name, bank_name, account_number, ifsc, pan FROM employee_payroll_details
                WHERE employee_id = 'legacy-payroll-user'
                """).query().singleRow();
        assertTrue(stored.values().stream().allMatch(value -> value.toString().startsWith("enc:v1:")));
        assertNotEquals("00023456", jdbc.sql("SELECT account_number FROM employee_payroll_detail_change_requests WHERE id = 'legacy-request'")
                .query(String.class).single());
        assertNotEquals("ABCCD2345E", jdbc.sql("SELECT company_pan FROM payroll_settings WHERE company_id = 'legacy-payroll-company'")
                .query(String.class).single());
    }

    @Test
    void apiTokensRotateRevokeAndUseTheAccountRole() throws Exception {
        String email = "owner@jwt-test.test";
        String password = "TestWorkspace-Password-123";
        registerRecruitingCompany("JWT Test Workspace", email, password);
        mvc.perform(post("/api/auth/token").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", "IncorrectPassword-123"))))
                .andExpect(status().isUnauthorized());
        String credentials = json(Map.of("email", email, "password", password));
        MvcResult issued = mvc.perform(post("/api/auth/token").contentType(MediaType.APPLICATION_JSON).content(credentials)
                        .header("X-Request-ID", "jwt-test-request"))
                .andExpect(status().isOk()).andExpect(header().string("X-Request-ID", "jwt-test-request"))
                .andExpect(header().string("Cache-Control", "no-store")).andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.tokenType").value("Bearer")).andReturn();
        JsonNode first = JSON.readTree(issued.getResponse().getContentAsString());
        var valid = jwtDecoder.decode(first.get("accessToken").asText());
        Instant now = Instant.now();
        var expired = JwtClaimsSet.builder().claims(claims -> claims.putAll(valid.getClaims()))
                .issuedAt(now.minusSeconds(60)).expiresAt(now.minusSeconds(1)).build();
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expired))
                .getTokenValue();
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
        String bearer = "Bearer " + first.get("accessToken").asText();
        mvc.perform(get("/api/me").header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("COMPANY_ADMIN"));
        mvc.perform(get("/api/companies").header("Authorization", bearer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/me").session(login(email, password)).header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/recruitment").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test Candidate\",\"email\":\"candidate@jwt-test.test\",\"position\":\"Analyst\"}"))
                .andExpect(status().isCreated());

        String refreshInput = json(Map.of("refreshToken", first.get("refreshToken").asText()));
        MvcResult refreshed = mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(refreshInput))
                .andExpect(status().isOk()).andExpect(jsonPath("$.refreshExpiresAt").value(first.get("refreshExpiresAt").asText()))
                .andReturn();
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(refreshInput))
                .andExpect(status().isUnauthorized());
        JsonNode second = JSON.readTree(refreshed.getResponse().getContentAsString());
        mvc.perform(post("/api/auth/revoke").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", second.get("refreshToken").asText()))))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + second.get("accessToken").asText()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerIncludesEveryApiRouteAndSecurityFilterEndpoints() throws Exception {
        MvcResult response = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn();
        JsonNode api = JSON.readTree(response.getResponse().getContentAsString());
        assertEquals("WorkHarbor HR API", api.path("info").path("title").asText());
        JsonNode paths = api.get("paths");
        routes.getHandlerMethods().keySet().forEach(mapping -> {
            for (String path : mapping.getPatternValues()) {
                if (!path.startsWith("/api/")) continue;
                assertTrue(paths.has(path), "Missing OpenAPI path: " + path);
                for (var method : mapping.getMethodsCondition().getMethods()) {
                    assertTrue(paths.get(path).has(method.name().toLowerCase(Locale.ROOT)),
                            "Missing OpenAPI operation: " + method + " " + path);
                }
            }
        });
        assertTrue(paths.path("/api/login").has("post"));
        assertTrue(paths.path("/api/logout").has("post"));
        assertTrue(paths.path("/api/recruitment/{id}/hire").path("post").path("responses").path("201")
                .path("content").size() > 0);
    }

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
            String url = environment("WORKHARBOR_TEST_DATABASE_JDBC_URL", "DATABASE_JDBC_URL");
            String username = environment("WORKHARBOR_TEST_DATABASE_USER", "DATABASE_USER");
            String password = environment("WORKHARBOR_TEST_DATABASE_PASSWORD", "DATABASE_PASSWORD");
            String schema = "workharbor_test_" + UUID.randomUUID().toString().replace("-", "");
            TestDatabase database = new TestDatabase(url, username, password, schema);
            database.createSchema(schema);
            database.seedLegacyPayroll();
            return database;
        }

        void seedLegacyPayroll() {
            var source = new DriverManagerDataSource(applicationUrl(), username, password);
            DatabasePopulatorUtils.execute(new ResourceDatabasePopulator(new ClassPathResource("schema.sql")), source);
            var jdbc = JdbcClient.create(source);
            jdbc.sql("INSERT INTO companies (id, name, created_on) VALUES ('legacy-payroll-company', 'Legacy Workspace', CURRENT_DATE)").update();
            jdbc.sql("""
                    INSERT INTO accounts (id, company_id, email, name, password_hash, role)
                    VALUES ('legacy-payroll-user', 'legacy-payroll-company', 'legacy-payroll@fixture.test',
                            'Legacy Employee', 'unusable-test-password', 'COMPANY_ADMIN')
                    """).update();
            jdbc.sql("""
                    INSERT INTO employee_payroll_details (employee_id, company_id, account_holder_name, bank_name, account_number, ifsc, pan)
                    VALUES ('legacy-payroll-user', 'legacy-payroll-company', 'Legacy Employee', 'Legacy Branch', '00012345', 'TEST0001234', 'ABCDE1234F')
                    """).update();
            jdbc.sql("""
                    INSERT INTO employee_payroll_detail_change_requests (id, employee_id, company_id, requested_by, account_number, pan, status)
                    VALUES ('legacy-request', 'legacy-payroll-user', 'legacy-payroll-company', 'legacy-payroll-user', '00023456', 'ABCCE3456D', 'PENDING')
                    """).update();
            jdbc.sql("INSERT INTO payroll_settings (company_id, company_pan) VALUES ('legacy-payroll-company', 'ABCCD2345E')").update();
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
    void registrationGuidedSetupInvitationsAndManagerAuthorizationWorkTogether() throws Exception {
        String ownerEmail = "owner@workharbor.test";
        String ownerPassword = "CompanyOwnerPassword-123";

        mvc.perform(post("/api/registration/check").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegistrationCheck("Northwind Studio", ownerEmail))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicateName").value(false));

        MvcResult registered = mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new Registration("Northwind Studio", "Ari Owner", ownerEmail,
                                ownerPassword, ownerPassword, true, true))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.accountId").isNotEmpty()).andReturn();
        assertNotNull(registered.getResponse().getContentAsString());
        MockHttpSession ownerSession = login(ownerEmail, ownerPassword);
        mvc.perform(multipart("/api/company-profile/logo").file(new MockMultipartFile("file", "company-logo.png",
                        "image/png", tinyPng())).session(ownerSession).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/me").session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("COMPANY_ADMIN"))
                .andExpect(jsonPath("$.workspaceViews").value(org.hamcrest.Matchers.contains("COMPANY", "EMPLOYEE")));

        mvc.perform(patch("/api/company-setup/progress").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"step\":2}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/company-profile").session(ownerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$.setupStep").value(2));

        mvc.perform(post("/api/registration/check").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegistrationCheck("Northwind Studio", "another@workharbor.test"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicateName").value(true))
                .andExpect(jsonPath("$.matchingDomain").value(true));
        mvc.perform(post("/api/registration/check").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegistrationCheck("Different Workspace", "someone@workharbor.test"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicateName").value(false))
                .andExpect(jsonPath("$.matchingDomain").value(true));
        mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new Registration("Northwind Studio", "Different Owner", "other@elsewhere.test",
                                "AnotherPassword-1234", "AnotherPassword-1234", true, true))))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/people").session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new NewPerson("Morgan Manager", "manager@workharbor.test", "MANAGER"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.setupUrl").isNotEmpty());
        mvc.perform(get("/api/invitations").session(ownerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("PENDING"));

        String regeneratedSetupLink = mvc.perform(post("/api/invitations/" + invitationId(ownerSession) + "/resend").session(ownerSession).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.setupUrl").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String managerSetupToken = tokenFrom(JSON.readTree(regeneratedSetupLink).get("setupUrl").asText());

        mvc.perform(post("/api/password/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordReset(managerSetupToken, "ManagerAccountPassword-123"))))
                .andExpect(status().isNoContent());
        MockHttpSession managerSession = login("manager@workharbor.test", "ManagerAccountPassword-123");
        mvc.perform(get("/api/me").session(managerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.workspaceViews").value(org.hamcrest.Matchers.contains("MANAGER", "EMPLOYEE")));
        mvc.perform(get("/api/invitations").session(managerSession)).andExpect(status().isForbidden());

        mvc.perform(post("/api/people").session(managerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new NewPerson("Taylor Employee", "employee@workharbor.test", "EMPLOYEE", null,
                                java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")), "Analyst", "Operations", null, null, null))))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/people").session(managerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("employee@workharbor.test"));
        mvc.perform(post("/api/people").session(managerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new NewPerson("Unauthorized Manager", "other-manager@workharbor.test", "MANAGER"))))
                .andExpect(status().isForbidden());

        JsonNode ownerPeople = JSON.readTree(mvc.perform(get("/api/people").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String managerId = findAccount(ownerPeople, "manager@workharbor.test");
        String employeeId = findAccount(ownerPeople, "employee@workharbor.test");
        java.time.LocalDate today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        String profile = "{\"employmentType\":\"FULL_TIME\"}";
        mvc.perform(patch("/api/people/" + managerId + "/profile").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(profile))
                .andExpect(status().isNoContent());
        String employeeProfile = "{\"employmentType\":\"FULL_TIME\",\"phone\":\"+91-9000000012\",\"personalEmail\":\"private@workharbor.test\",\"address\":\"Private home address\",\"emergencyContactName\":\"Private contact\",\"emergencyContactPhone\":\"+91-9000000013\"}";
        mvc.perform(patch("/api/people/" + employeeId + "/profile").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(employeeProfile))
                .andExpect(status().isNoContent());
        mvc.perform(patch("/api/people/" + employeeId + "/lifecycle").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\",\"effectiveDate\":\"" + today + "\"}"))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/people/" + employeeId + "/pay-components").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Transport allowance\",\"componentType\":\"EARNING\",\"monthlyAmount\":1000}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/people/" + employeeId + "/pay-components").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Monthly recovery\",\"componentType\":\"EMPLOYEE_DEDUCTION\",\"monthlyAmount\":100}"))
                .andExpect(status().isCreated());
        addStartingSalary(ownerSession, employeeId, today.withDayOfMonth(1), "30000.00",
                "[{\"name\":\"Transport allowance\",\"componentType\":\"EARNING\",\"monthlyAmount\":1000},"
                        + "{\"name\":\"Monthly recovery\",\"componentType\":\"EMPLOYEE_DEDUCTION\",\"monthlyAmount\":100}]");
        mvc.perform(post("/api/people/" + employeeId + "/offer-letter/generate").session(ownerSession).with(csrf()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.category").value("OFFER_LETTER"));
        mvc.perform(post("/api/people/" + employeeId + "/offer-acceptance").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("acceptedOn", today))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.setupUrl").isNotEmpty());
        mvc.perform(patch("/api/people/" + employeeId + "/lifecycle").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\",\"effectiveDate\":\"" + today + "\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/people/" + employeeId + "/profile").session(managerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Taylor Employee"))
                .andExpect(jsonPath("$.phone").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.personalEmail").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.address").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.emergencyContactName").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.emergencyContactPhone").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.salaryAmount").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.salaryCurrency").value(org.hamcrest.Matchers.nullValue()));
        mvc.perform(get("/api/people/" + employeeId + "/documents").session(managerSession))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/people/" + employeeId + "/salary-revisions").session(managerSession))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/people/" + employeeId + "/tasks").session(managerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Prepare laptop\",\"description\":\"Set up the workstation\",\"taskType\":\"TASK\",\"assigneeId\":\"" + managerId + "\",\"dueDate\":\"" + today + "\"}"))
                .andExpect(status().isCreated());
        JsonNode managerTasks = JSON.readTree(mvc.perform(get("/api/people/" + employeeId + "/tasks").session(managerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String managerTaskId = null;
        for (JsonNode task : managerTasks) {
            if ("Prepare laptop".equals(task.path("title").asText())) managerTaskId = task.path("id").asText();
        }
        assertNotNull(managerTaskId);
        mvc.perform(patch("/api/people/" + employeeId + "/tasks/" + managerTaskId).session(managerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/people/" + employeeId + "/reviews").session(managerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"periodStart\":\"" + today.withDayOfMonth(1) + "\",\"periodEnd\":\"" + today + "\",\"rating\":4.5,\"summary\":\"Strong onboarding progress\"}"))
                .andExpect(status().isCreated());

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
        mvc.perform(put("/api/attendance/my").session(managerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"workDate\":\"" + today
                                + "\",\"status\":\"PRESENT\",\"note\":\"Manager self entry\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/attendance/confirm").session(managerSession).with(csrf())
                        .param("year", String.valueOf(today.getYear())).param("month", String.valueOf(today.getMonthValue())))
                .andExpect(status().isOk());
        JsonNode confirmedTeamAttendance = JSON.readTree(mvc.perform(get("/api/attendance").session(managerSession)
                        .param("year", String.valueOf(today.getYear())).param("month", String.valueOf(today.getMonthValue())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        boolean teamRecordConfirmedByManager = false;
        for (JsonNode row : confirmedTeamAttendance) {
            if (employeeId.equals(row.path("employeeId").asText())) {
                teamRecordConfirmedByManager = "Morgan Manager".equals(row.path("confirmedBy").asText())
                        && !row.path("confirmedAt").isMissingNode() && !row.path("confirmedAt").isNull();
            }
        }
        assertTrue(teamRecordConfirmedByManager);
        mvc.perform(get("/api/attendance").session(managerSession).param("year", String.valueOf(today.getYear()))
                        .param("month", String.valueOf(today.getMonthValue())).param("selfOnly", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].employeeId").value(managerId));
        mvc.perform(get("/api/attendance/history").session(managerSession).param("year", String.valueOf(today.getYear()))
                        .param("month", String.valueOf(today.getMonthValue())).param("selfOnly", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].newNote").value("Manager self entry"));
        addStartingSalary(ownerSession, managerId, today.withDayOfMonth(1), "40000.00", "[]");
        ObjectNode payrollSettings = (ObjectNode) JSON.readTree(mvc.perform(get("/api/payroll/settings").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        payrollSettings.put("legalName", "Northwind Studio Pvt Ltd").put("lwfEnabled", true)
                .put("lwfDeductionMonth", today.getMonthValue()).put("companyPan", "AABCN9876R");
        mvc.perform(put("/api/payroll/settings").session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(payrollSettings)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.lwfEnabled").value(true))
                .andExpect(jsonPath("$.companyPan").value("AABCN9876R"));

        mvc.perform(post("/api/leave-policies").session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leaveTypeId\":\"ANNUAL\",\"annualAllowance\":24,\"monthlyAccrual\":2,\"carryoverLimit\":0,\"effectiveOn\":\"2020-01-01\"}"))
                .andExpect(status().isNoContent());
        java.time.LocalDate leaveStart = today.withDayOfMonth(1).minusMonths(1)
                .with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.WEDNESDAY));
        java.time.LocalDate leaveEnd = leaveStart.plusDays(1);
        mvc.perform(post("/api/leave").session(managerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"ANNUAL\",\"start\":\"" + leaveStart + "\",\"end\":\"" + leaveEnd + "\"}"))
                .andExpect(status().isCreated());
        JsonNode pending = JSON.readTree(mvc.perform(get("/api/reviews").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String leaveId = pending.get(0).get("id").asText();
        mvc.perform(patch("/api/reviews/" + leaveId).session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"note\":\"Approved for baseline test\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/employee-balances").session(managerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].used").value(2));

        MvcResult draftResult = mvc.perform(post("/api/payroll/runs").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"year\":" + today.getYear() + ",\"month\":" + today.getMonthValue()
                                + ",\"acknowledgeUnconfirmedAttendance\":true}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.employeeCount").value(2)).andReturn();
        String runId = JSON.readTree(draftResult.getResponse().getContentAsString()).get("id").asText();
        mvc.perform(put("/api/people/" + employeeId + "/attendance").session(managerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"workDate\":\"" + today + "\",\"status\":\"PRESENT\"}"))
                .andExpect(status().isConflict());
        JsonNode payrollRows = JSON.readTree(mvc.perform(get("/api/payroll/runs/" + runId + "/items").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String employeeItemId = findAccount(payrollRows, "employee@workharbor.test");
        String payrollPath = "/api/payroll/runs/" + runId;
        MockHttpSession secondOwnerSession = login(ownerEmail, ownerPassword);
        var adjustment = patch(payrollPath + "/items/" + employeeId).session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variableEarnings\":500,\"lopDays\":0.5,\"taxWithheld\":200,\"otherDeductions\":50,\"notes\":\"Reviewed\"}");
        assertEquals(200, overlapRequests(adjustment,
                post(payrollPath + "/approve").session(secondOwnerSession).with(csrf()))
                .getResponse().getStatus());
        mvc.perform(get(payrollPath + "/items").session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.employeeId == '" + employeeId + "')].grossPay",
                        org.hamcrest.Matchers.contains(31500.0)))
                .andExpect(jsonPath("$[?(@.employeeId == '" + employeeId + "')].netPay",
                        org.hamcrest.Matchers.contains(today.getMonthValue() == 2 ? 30275.0 : 30375.0)));
        mvc.perform(get("/api/payroll/payslips/" + employeeItemId).session(ownerSession)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payroll/payslips/" + employeeItemId + "/pdf").session(ownerSession))
                .andExpect(status().isNotFound());
        JsonNode invitations = JSON.readTree(mvc.perform(get("/api/invitations").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String employeeInvitationId = findAccount(invitations, "employee@workharbor.test");
        String employeeSetupLinkResponse = mvc.perform(post("/api/invitations/" + employeeInvitationId + "/resend").session(ownerSession).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.setupUrl").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String employeeSetupToken = tokenFrom(JSON.readTree(employeeSetupLinkResponse).get("setupUrl").asText());
        mvc.perform(post("/api/password/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordReset(employeeSetupToken, "EmployeeAccountPassword-123"))))
                .andExpect(status().isNoContent());
        MockHttpSession employeeSession = login("employee@workharbor.test", "EmployeeAccountPassword-123");
        LocalDate reportLeaveStart = today.plusMonths(1).with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.WEDNESDAY));
        mvc.perform(post("/api/leave").session(employeeSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"ANNUAL\",\"start\":\"" + reportLeaveStart + "\",\"end\":\"" + reportLeaveStart + "\"}"))
                .andExpect(status().isCreated());
        JsonNode managerLeaveReviews = JSON.readTree(mvc.perform(get("/api/reviews").session(managerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].employeeName").value("Taylor Employee"))
                .andReturn().getResponse().getContentAsString());
        String reportLeaveId = managerLeaveReviews.get(0).get("id").asText();
        mvc.perform(patch("/api/reviews/" + reportLeaveId).session(managerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\",\"note\":\"Approved by the reporting manager\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/reviews").session(managerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("APPROVED"));
        String employeeBank = "/api/people/" + employeeId + "/payroll-details";
        mvc.perform(put(employeeBank).session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pan\":\"SYNTHETIC-INVALID-PAN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Check the payroll fields and try again."));
        mvc.perform(put("/api/people/" + managerId + "/payroll-details").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of(
                                "accountNumber", "0000987654", "ifsc", "TEST0001234", "pan", "ABCDE1234F"))))
                .andExpect(status().isOk());
        MvcResult requestedBank = mvc.perform(post(employeeBank + "/change-request").session(employeeSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of(
                                "accountHolderName", "Taylor Employee", "bankName", "Demo Bank",
                                "accountNumber", "0000123456", "ifsc", "TEST0002345", "pan", "ABCDF2345G"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedAccountNumber").value(org.hamcrest.Matchers.endsWith("3456"))).andReturn();
        String requestId = JSON.readTree(requestedBank.getResponse().getContentAsString()).get("id").asText();
        String bankRequest = "/api/bank-details/change-requests/" + requestId;
        mvc.perform(post(bankRequest + "/reveal").session(ownerSession).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accountNumber").value("0000123456"))
                .andExpect(jsonPath("$.pan").value("ABCDF2345G"));
        assertEquals(409, overlapRequests(
                patch(bankRequest).session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"),
                patch(bankRequest).session(secondOwnerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":false}")).getResponse().getStatus());
        assertEquals("APPROVED", employeeBankRequests.findById(requestId).orElseThrow().getStatus());
        mvc.perform(post(employeeBank + "/reveal").session(managerSession).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(employeeBank + "/reveal").session(employeeSession).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accountNumber").value("0000123456"));
        var encryptedBank = jdbc.sql("SELECT account_number, pan FROM employee_payroll_details WHERE employee_id = :id")
                .param("id", employeeId).query().singleRow();
        assertTrue(encryptedBank.values().stream().allMatch(value -> value.toString().startsWith("enc:v1:")));
        String transfer = "/api/payroll/runs/" + runId + "/bank-transfer.csv";
        mvc.perform(get(transfer).session(employeeSession)).andExpect(status().isForbidden());
        mvc.perform(get(transfer).session(ownerSession)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"0000123456\",\"TEST0002345\"")));
        byte[] offerBytes = "%PDF-1.4\n% Sample offer letter".getBytes(StandardCharsets.US_ASCII);
        var offerLetter = new MockMultipartFile("file", "offer-letter.pdf", "application/pdf", offerBytes);
        mvc.perform(multipart("/api/employee-documents").file(offerLetter).param("category", "OFFER_LETTER")
                        .session(employeeSession).with(csrf())).andExpect(status().isForbidden());
        var falsePdf = new MockMultipartFile("file", "offer-letter.pdf", "application/pdf", new byte[] {1, 2, 3});
        mvc.perform(multipart("/api/people/" + employeeId + "/documents").file(falsePdf).param("category", "OFFER_LETTER")
                        .session(ownerSession).with(csrf())).andExpect(status().isBadRequest());
        MvcResult offer = mvc.perform(multipart("/api/people/" + employeeId + "/documents").file(offerLetter)
                        .param("category", "OFFER_LETTER").session(ownerSession).with(csrf()))
                .andExpect(status().isCreated()).andReturn();
        String documentPath = "/api/documents/" + JSON.readTree(offer.getResponse().getContentAsString()).get("id").asText();
        mvc.perform(get(documentPath).session(employeeSession)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF)).andExpect(content().bytes(offerBytes))
                .andExpect(header().string("Cache-Control", "private, no-store"));
        mvc.perform(get(documentPath).session(managerSession)).andExpect(status().isForbidden());
        mvc.perform(delete(documentPath).session(employeeSession).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/api/payroll/runs/" + runId + "/paid").session(ownerSession).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(post("/api/payroll/runs/" + runId + "/paid").session(ownerSession).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/payroll/notifications").session(employeeSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].documentId").value(employeeItemId));
        String markRead = "/api/payroll/notifications/PAYSLIP/" + employeeItemId + "/read";
        mvc.perform(put(markRead).session(managerSession).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(put(markRead).session(employeeSession).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/payroll/notifications").session(employeeSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].readAt").isNotEmpty());
        mvc.perform(get("/api/payroll/my-payslips/summary").param("year", String.valueOf(today.getYear())).session(employeeSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].paidMonths").value(1))
                .andExpect(jsonPath("$[0].grossPay").value(31500))
                .andExpect(jsonPath("$[0].netPay").value(today.getMonthValue() == 2 ? 30275 : 30375));
        MvcResult pdf = mvc.perform(get("/api/payroll/payslips/" + employeeItemId + "/pdf").session(employeeSession))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Cache-Control", "private, no-store")).andReturn();
        try (var document = Loader.loadPDF(pdf.getResponse().getContentAsByteArray())) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Monthly payslip"));
            assertTrue(text.contains("Taylor Employee"));
            assertTrue(text.contains(today.getMonthValue() == 2 ? "30275.00" : "30375.00"));
            boolean containsLogo = false;
            for (var name : document.getPage(0).getResources().getXObjectNames()) {
                if (document.getPage(0).getResources().getXObject(name) instanceof PDImageXObject) containsLogo = true;
            }
            assertTrue(containsLogo, "The downloaded payslip should include the company's uploaded logo.");
        }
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
        Set<String> payslipFields = new HashSet<>();
        legacyPayslip.fieldNames().forEachRemaining(payslipFields::add);
        assertEquals(Set.of("id", "employeeId", "employeeName", "workEmail", "companyName", "legalName", "currency",
                "periodYear", "periodMonth", "baseSalary", "recurringEarnings", "variableEarnings", "grossPay", "lopDays",
                "lopDeduction", "professionalTax", "lwfEmployee", "recurringDeductions", "taxWithheld", "otherDeductions",
                "netPay", "employerContributions", "paidAt", "statutoryWages", "deductionLines", "employerContributionLines",
                "adjustmentLines", "runStatus", "revision", "revisionDate", "revisionReason"), payslipFields);
        String managerItemId = findAccount(payrollRows, "manager@workharbor.test");
        mvc.perform(get("/api/payroll/payslips/" + managerItemId).session(employeeSession)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payroll/payslips/" + managerItemId + "/pdf").session(employeeSession)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payroll/runs").session(employeeSession)).andExpect(status().isForbidden());

        mvc.perform(get("/api/attendance").session(ownerSession).param("year", String.valueOf(today.getYear()))
                        .param("month", String.valueOf(today.getMonthValue())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].employeeId").value(org.hamcrest.Matchers.containsInAnyOrder(managerId, employeeId)));

        mvc.perform(patch("/api/people/" + employeeId + "/lifecycle").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "OFFBOARDED", "effectiveDate", today,
                                "reason", "Test employment ended", "exitReason", "RESIGNATION"))))
                .andExpect(status().isNoContent());
        var settlements = JSON.readTree(mvc.perform(get("/api/payroll/settlements").session(ownerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String settlementId = settlements.get(0).get("id").asText();
        String settlementPdf = "/api/payroll/settlement-payslips/" + settlementId + "/pdf";
        mvc.perform(get(settlementPdf).session(employeeSession)).andExpect(status().isNotFound());
        String settlementPath = "/api/payroll/settlements/" + settlementId;
        assertEquals(409, overlapRequests(
                post(settlementPath + "/approve").session(ownerSession).with(csrf()),
                post(settlementPath + "/lines").session(secondOwnerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lineType\":\"EARNING\",\"name\":\"Other pay\",\"amount\":100,\"reason\":\"Final review\"}"))
                .getResponse().getStatus());
        mvc.perform(post(settlementPath + "/paid").session(ownerSession).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(settlementPdf).session(managerSession)).andExpect(status().isNotFound());
        MvcResult finalPdf = mvc.perform(get(settlementPdf).session(employeeSession))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF)).andReturn();
        try (var document = Loader.loadPDF(finalPdf.getResponse().getContentAsByteArray())) {
            assertTrue(new PDFTextStripper().getText(document).contains("Full and final settlement"));
        }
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
        MockHttpSession ownerASession = login(ownerAEmail, ownerPassword);
        MockHttpSession ownerBSession = login(ownerBEmail, ownerPassword);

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
                        .content("{\"employmentType\":\"FULL_TIME\"}"))
                .andExpect(status().isNoContent());
        addStartingSalary(ownerBSession, workspaceBEmployeeId, today.withDayOfMonth(1), "18000.00", "[]");
        MvcResult workspaceBRun = mvc.perform(post("/api/payroll/runs").session(ownerBSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":" + today.getYear() + ",\"month\":" + today.getMonthValue()
                                + ",\"acknowledgeUnconfirmedAttendance\":true}"))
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
        mvc.perform(get("/api/payroll/payslips/" + workspaceBItemId + "/pdf").session(ownerASession)).andExpect(status().isNotFound());
    }

    @Test
    void recruitmentIsCompanyScopedAndStartsOnboardingOnce() throws Exception {
        String password = "RecruitmentOwnerPassword-123";
        String owner = "owner@recruitment-a.test";
        String otherOwner = "owner@recruitment-b.test";
        registerRecruitingCompany("Recruitment A", owner, password);
        registerRecruitingCompany("Recruitment B", otherOwner, password);
        MockHttpSession ownerSession = login(owner, password);
        MockHttpSession otherSession = login(otherOwner, password);
        String email = "candidate@recruitment-a.test";
        String application = json(Map.of("fullName", "Test Candidate", "email", email, "position", "Analyst"));

        mvc.perform(get("/api/recruitment")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/recruitment").with(user("employee").roles("EMPLOYEE"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/recruitment").session(ownerSession).contentType(MediaType.APPLICATION_JSON)
                .content(application)).andExpect(status().isForbidden());

        MvcResult created = mvc.perform(post("/api/recruitment").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(application))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.stage").value("APPLIED")).andReturn();
        String candidatePath = "/api/recruitment/" + JSON.readTree(created.getResponse().getContentAsString()).get("id").asText();
        String shortlist = "{\"action\":\"SHORTLIST\"}";
        mvc.perform(get("/api/recruitment").session(otherSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch(candidatePath + "/stage").session(otherSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(shortlist))
                .andExpect(status().isNotFound());

        String interview = json(Map.of("interviewAt", OffsetDateTime.now().plusDays(2).toString(),
                "location", "Meeting room B"));
        mvc.perform(put(candidatePath + "/interview").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(interview))
                .andExpect(status().isConflict());
        mvc.perform(patch(candidatePath + "/stage").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(shortlist))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stage").value("SHORTLISTED"));
        mvc.perform(put(candidatePath + "/interview").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(interview))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stage").value("INTERVIEW_SCHEDULED"));
        mvc.perform(patch(candidatePath + "/stage").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"action\":\"RECORD_OFFER\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stage").value("OFFERED"));

        LocalDate startDate = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")).plusDays(5);
        String hire = json(Map.of("startDate", startDate.toString(), "department", "Operations",
                "monthlySalary", 42000, "salaryCurrency", "INR"));
        MvcResult hired = mvc.perform(post(candidatePath + "/hire").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(hire))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.setupUrl").isEmpty()).andExpect(jsonPath("$.offerLetterDocumentId").isNotEmpty()).andReturn();
        JsonNode hireResult = JSON.readTree(hired.getResponse().getContentAsString());
        String employeeId = hireResult.get("employeeId").asText();
        MvcResult accepted = mvc.perform(post("/api/people/" + employeeId + "/offer-acceptance").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("acceptedOn",
                                LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"))))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.setupUrl").isNotEmpty()).andReturn();
        assertTrue(LINK_TOKEN.matcher(JSON.readTree(accepted.getResponse().getContentAsString()).get("setupUrl").asText()).find());
        mvc.perform(post(candidatePath + "/hire").session(ownerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(hire))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/recruitment").session(ownerSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].stage").value("HIRED"))
                .andExpect(jsonPath("$[0].employeeId").value(employeeId));
        mvc.perform(get("/api/people").session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + employeeId + "')].employmentStatus")
                        .value(org.hamcrest.Matchers.contains("ONBOARDING")));
    }

    private void registerRecruitingCompany(String company, String email, String password) throws Exception {
        mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new Registration(company, "Recruiting Owner", email, password, password, true, true))))
                .andExpect(status().isCreated());
    }

    @Test
    void onboardingWithStartingSalaryGeneratesOfferAndActivatesEmployee() throws Exception {
        String company = "Offer Letter Onboarding";
        String ownerEmail = "owner@offer-onboarding.test";
        String ownerPassword = "CompanyOwnerPassword-123";
        String employeeEmail = "analyst@offer-onboarding.test";
        String employeePassword = "EmployeeAccountPassword-123";
        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        registerRecruitingCompany(company, ownerEmail, ownerPassword);
        MockHttpSession owner = login(ownerEmail, ownerPassword);

        MvcResult templateResponse = mvc.perform(post("/api/onboarding/templates").session(owner).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Employee starter", "targetRole", "EMPLOYEE"))))
                .andExpect(status().isCreated()).andReturn();
        String templateId = JSON.readTree(templateResponse.getResponse().getContentAsString()).get("id").asText();
        mvc.perform(post("/api/onboarding/templates/" + templateId + "/items").session(owner).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("itemType", "TASK", "title", "Prepare laptop and work email",
                                "description", "Set up the employee's equipment and account.", "dueAfterDays", 0,
                                "assigneeRole", "OWNER"))))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/onboarding/templates/" + templateId + "/items").session(owner).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("itemType", "DOCUMENT", "title", "Collect PAN and bank details",
                                "description", "Collect the payroll documents needed for setup.", "dueAfterDays", 7,
                                "assigneeRole", "EMPLOYEE"))))
                .andExpect(status().isCreated());

        ObjectNode input = JSON.createObjectNode()
                .put("name", "Taylor Analyst").put("email", employeeEmail).put("role", "EMPLOYEE")
                .put("startDate", today.toString()).put("jobTitle", "Analyst").put("department", "Finance")
                .put("departmentId", "").put("teamId", "").put("locationId", "")
                .put("monthlySalary", 45000).put("salaryCurrency", "INR");
        MvcResult created = mvc.perform(post("/api/people").session(owner).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(input)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.offerLetterDocumentId").isNotEmpty())
                .andExpect(jsonPath("$.setupUrl").isEmpty()).andReturn();
        JsonNode employee = JSON.readTree(created.getResponse().getContentAsString());
        String employeePath = "/api/people/" + employee.get("id").asText();
        String documentId = employee.get("offerLetterDocumentId").asText();
        String documentPath = "/api/documents/" + documentId;
        mvc.perform(get(employeePath + "/tasks").session(owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Prepare laptop and work email"))
                .andExpect(jsonPath("$[1].title").value("Collect PAN and bank details"));
        mvc.perform(patch(employeePath + "/lifecycle").session(owner).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "ACTIVE", "effectiveDate", today))))
                .andExpect(status().isConflict());
        MvcResult downloaded = mvc.perform(get(documentPath).session(owner)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF)).andReturn();
        byte[] pdf = downloaded.getResponse().getContentAsByteArray();
        try (var letter = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(letter);
            assertTrue(text.contains(company));
            assertTrue(text.contains("Taylor Analyst"));
            assertTrue(text.contains("Monthly salary: INR 45000.00"));
            assertTrue(text.contains("recorded in WorkHarbor"));
        }
        mvc.perform(post(employeePath + "/offer-letter/generate").session(owner).with(csrf()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.category").value("OFFER_LETTER"));
        mvc.perform(get(documentPath)).andExpect(status().isUnauthorized());

        MvcResult accepted = mvc.perform(post(employeePath + "/offer-acceptance").session(owner).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("acceptedOn", today))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.setupUrl").isNotEmpty()).andReturn();
        String token = tokenFrom(JSON.readTree(accepted.getResponse().getContentAsString()).get("setupUrl").asText());
        mvc.perform(post("/api/password/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordReset(token, employeePassword))))
                .andExpect(status().isNoContent());
        MockHttpSession employeeSession = login(employeeEmail, employeePassword);
        mvc.perform(get("/api/me").session(employeeSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.employmentStatus").value("ONBOARDING"));
        mvc.perform(patch(employeePath + "/lifecycle").session(owner).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "ACTIVE", "effectiveDate", today))))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/me").session(employeeSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.employmentStatus").value("ACTIVE"));
        mvc.perform(get("/api/employee-documents").session(employeeSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", org.hamcrest.Matchers.hasItem(documentId)));
        mvc.perform(get(documentPath).session(employeeSession)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF)).andExpect(content().bytes(pdf));
    }

    @Test
    void changingPasswordExpiresOtherBrowserSessions() throws Exception {
        String email = "owner@password-change.test";
        String password = "CompanyOwnerPassword-123";
        String replacement = "UpdatedCompanyPassword-456";
        registerRecruitingCompany("Password Change Workspace", email, password);
        MockHttpSession current = login(email, password);
        MockHttpSession other = login(email, password);

        mvc.perform(post("/api/password").session(current).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("current", password, "replacement", replacement))))
                .andExpect(status().isNoContent());
        assertTrue(current.isInvalid());
        mvc.perform(get("/api/me").session(other)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").session(login(email, replacement))).andExpect(status().isOk());
    }

    private MvcResult overlapRequests(RequestBuilder firstRequest, RequestBuilder competingRequest) throws Exception {
        var transaction = new TransactionTemplate(transactionManager);
        var competingBackend = new CompletableFuture<Integer>();
        try (var executor = Executors.newSingleThreadExecutor()) {
            Future<MvcResult> competing = transaction.execute(ignored -> {
                int firstBackend = jdbc.sql("SELECT pg_backend_pid()").query(Integer.class).single();
                assertDoesNotThrow(() -> mvc.perform(firstRequest).andExpect(status().isOk()));
                Future<MvcResult> result = executor.submit(() -> transaction.execute(worker -> {
                    jdbc.sql("SET LOCAL lock_timeout = '10s'").update();
                    competingBackend.complete(jdbc.sql("SELECT pg_backend_pid()").query(Integer.class).single());
                    MvcResult response = assertDoesNotThrow(() -> mvc.perform(competingRequest).andReturn());
                    if (response.getResponse().getStatus() >= 400) worker.setRollbackOnly();
                    return response;
                }));
                int waitingBackend = assertDoesNotThrow(() -> competingBackend.get(5, TimeUnit.SECONDS));
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                // Release the first request only after PostgreSQL confirms that the second is waiting on it.
                while (!result.isDone() && System.nanoTime() < deadline) {
                    boolean blocked = jdbc.sql("SELECT :first = ANY(pg_blocking_pids(:waiting))")
                            .param("first", firstBackend).param("waiting", waitingBackend).query(Boolean.class).single();
                    if (blocked) return result;
                    assertDoesNotThrow(() -> Thread.sleep(20));
                }
                throw new AssertionError("The competing request did not wait for the first transaction.");
            });
            return competing.get(10, TimeUnit.SECONDS);
        }
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/login").with(csrf()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("email", email).param("password", password))
                .andExpect(status().isNoContent()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private String invitationId(MockHttpSession session) throws Exception {
        JsonNode rows = JSON.readTree(mvc.perform(get("/api/invitations").session(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        return rows.get(0).get("id").asText();
    }

    private void addStartingSalary(MockHttpSession ownerSession, String employeeId, java.time.LocalDate effectiveFrom,
                                   String monthlyAmount, String components) throws Exception {
        String previewRequest = "{\"effectiveFrom\":\"" + effectiveFrom + "\",\"monthlyAmount\":" + monthlyAmount
                + ",\"currency\":\"INR\",\"payFrequency\":\"MONTHLY\",\"reason\":\"Starting salary\",\"previewedArrearsTotal\":0,\"components\":" + components + "}";
        MvcResult preview = mvc.perform(post("/api/people/" + employeeId + "/salary-revisions/preview")
                        .session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(previewRequest))
                .andExpect(status().isOk()).andReturn();
        JsonNode previewBody = JSON.readTree(preview.getResponse().getContentAsString());
        String revisionRequest = previewRequest.replace("\"previewedArrearsTotal\":0",
                "\"previewedArrearsTotal\":" + previewBody.get("totalArrears").asText());
        mvc.perform(post("/api/people/" + employeeId + "/salary-revisions")
                        .session(ownerSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(revisionRequest))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.monthlyAmount").value(Double.parseDouble(monthlyAmount)));
    }

    private byte[] tinyPng() throws java.io.IOException {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xff1c372d);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        }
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
        assertTrue(matcher.find(), "Expected a one-time token in the generated setup link.");
        return matcher.group(1);
    }

    private String json(Object value) throws Exception { return JSON.writeValueAsString(value); }
    private record RegistrationCheck(String company, String email) {}
    private record Registration(String company, String name, String email, String password, String passwordConfirmation,
                                boolean termsAccepted, boolean privacyAccepted) {}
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
