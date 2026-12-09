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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:paylume-integration;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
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

    @Autowired MockMvc mvc;
    @MockitoBean JavaMailSender mail;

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
                .andExpect(status().isOk()).andExpect(jsonPath("$.legalName").value("Northwind Studio Pvt Ltd"));
        String managerItemId = findAccount(payrollRows, "manager@paylume.test");
        mvc.perform(get("/api/payroll/payslips/" + managerItemId).session(employeeSession)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payroll/runs").session(employeeSession)).andExpect(status().isForbidden());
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
