package com.paylume.hr;

import static org.springframework.http.HttpStatus.NO_CONTENT;

import java.security.Principal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import com.paylume.hr.entity.AccountEntity;
import com.paylume.hr.repository.AccountRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/security/sessions")
class SecuritySessionController {
    record Member(String id, String name, String email, String role) {}
    record SessionSummary(String accountId, String name, String email, String role,
                          int activeSessions, OffsetDateTime lastActiveAt) {}

    private final HrService hr;
    private final AccountRepository accounts;
    private final SessionRegistry sessions;

    SecuritySessionController(HrService hr, AccountRepository accounts, SessionRegistry sessions) {
        this.hr = hr;
        this.accounts = accounts;
        this.sessions = sessions;
    }

    @GetMapping
    List<SessionSummary> list(Principal principal) {
        HrService.Person actor = hr.person(principal.getName());
        requireOwner(actor);
        List<Member> members = accounts.findAllByCompanyIdOrderByNameAscIdAsc(actor.companyId()).stream()
                .map(this::member).toList();
        return members.stream().map(member -> {
            List<org.springframework.security.core.session.SessionInformation> active = sessionsFor(member.email());
            OffsetDateTime last = active.stream().map(session -> OffsetDateTime.ofInstant(
                    session.getLastRequest().toInstant(), ZoneOffset.UTC)).max(OffsetDateTime::compareTo).orElse(null);
            return new SessionSummary(member.id(), member.name(), member.email(), member.role(), active.size(), last);
        }).toList();
    }

    @PostMapping("/{accountId}/revoke")
    @ResponseStatus(NO_CONTENT)
    void revoke(Principal principal, @PathVariable String accountId) {
        HrService.Person actor = hr.person(principal.getName());
        requireOwner(actor);
        if (actor.id().equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use Sign out to end your own session.");
        }
        Member member = accounts.findByIdAndCompanyId(accountId, actor.companyId()).map(this::member)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company account not found."));
        sessionsFor(member.email()).forEach(org.springframework.security.core.session.SessionInformation::expireNow);
    }

    private List<org.springframework.security.core.session.SessionInformation> sessionsFor(String email) {
        return sessions.getAllPrincipals().stream()
                .filter(user -> user instanceof UserDetails details && details.getUsername().equalsIgnoreCase(email))
                .flatMap(user -> sessions.getAllSessions(user, false).stream())
                .filter(session -> !session.isExpired()).toList();
    }

    private Member member(AccountEntity account) {
        return new Member(account.getId(), account.getName(), account.getEmail(), account.getRole());
    }

    private void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage company sessions.");
        }
    }
}
