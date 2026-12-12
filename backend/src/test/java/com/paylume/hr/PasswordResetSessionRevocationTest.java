package com.paylume.hr;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.paylume.hr.entity.AccountEntity;
import com.paylume.hr.entity.PasswordResetTokenEntity;
import com.paylume.hr.repository.AccountInvitationRepository;
import com.paylume.hr.repository.AccountRepository;
import com.paylume.hr.repository.PasswordResetTokenRepository;
import java.time.OffsetDateTime;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordResetSessionRevocationTest {
    @Test
    void resetExpiresOtherSessionsAndKeepsTheCurrentSession() {
        AccountRepository accounts = mock(AccountRepository.class);
        AccountInvitationRepository invitations = mock(AccountInvitationRepository.class);
        PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);
        JavaMailSender mail = mock(JavaMailSender.class);
        PasswordEncoder passwords = mock(PasswordEncoder.class);
        SessionRegistry sessions = mock(SessionRegistry.class);

        AccountEntity account = new AccountEntity();
        account.setId("account-id");
        account.setCompanyId("company-id");
        account.setEmail("owner@example.test");
        account.setEmploymentStatus("ACTIVE");
        when(accounts.findById("account-id")).thenReturn(Optional.of(account));
        when(passwords.encode("NewSecurePassword123")).thenReturn("encoded-password");

        PasswordResetTokenEntity token = new PasswordResetTokenEntity();
        token.setId("token-id");
        token.setAccountId("account-id");
        token.setExpiresAt(OffsetDateTime.now().plusMinutes(10));
        when(tokens.findForUpdateByTokenHash(org.mockito.ArgumentMatchers.anyString())).thenReturn(Optional.of(token));
        when(tokens.findAllByAccountIdAndIdNotAndUsedAtIsNull("account-id", "token-id")).thenReturn(List.of());
        when(invitations.findAllByAccountId("account-id")).thenReturn(List.of());

        UserDetails principal = User.withUsername("owner@example.test").password("hash").roles("COMPANY_ADMIN").build();
        SessionInformation current = new SessionInformation(principal, "current-session", new Date());
        SessionInformation other = new SessionInformation(principal, "other-session", new Date());
        when(sessions.getAllPrincipals()).thenReturn(List.of(principal));
        when(sessions.getAllSessions(principal, false)).thenReturn(List.of(current, other));

        PasswordResetService service = new PasswordResetService(accounts, invitations, tokens, mail, passwords,
                sessions, "no-reply@example.test", "https://paylume.example.test", true, 3, 15);
        service.resetPassword("single-use-token", "NewSecurePassword123", "current-session");

        assertFalse(current.isExpired());
        assertTrue(other.isExpired());
    }
}
