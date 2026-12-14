package com.workharbor.hr.security;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class BrowserSessionRevocation {
    private final SessionRegistry sessions;

    public BrowserSessionRevocation(SessionRegistry sessions) {
        this.sessions = sessions;
    }

    public void expireAfterCommit(String email, String retainedSessionId) {
        Runnable expire = () -> sessions.getAllPrincipals().stream()
                .filter(principal -> principal instanceof UserDetails details
                        && details.getUsername().equalsIgnoreCase(email))
                .flatMap(principal -> sessions.getAllSessions(principal, false).stream())
                .filter(session -> !session.getSessionId().equals(retainedSessionId))
                .forEach(SessionInformation::expireNow);
        // Revocation should only take effect once the credential change is durable.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { expire.run(); }
            });
        } else {
            expire.run();
        }
    }
}
