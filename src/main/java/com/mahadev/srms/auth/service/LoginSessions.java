package com.mahadev.srms.auth.service;

import com.mahadev.srms.auth.entity.AppUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Logs a user out everywhere. A session remembers the role it logged in with, so without this a login that was
 * switched off or given another role would keep its old access until the session ran out.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginSessions {

    private final SessionRegistry sessionRegistry;

    /** Ends the user's sessions once the change is saved, so they can't log in again on the old data. */
    public void endAfterCommit(AppUser user) {
        String username = user.getUsername();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                end(username);
            }
        });
    }

    private void end(String username) {
        int ended = 0;
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails details && details.getUsername().equalsIgnoreCase(username)) {
                for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                    session.expireNow();
                    ended++;
                }
            }
        }
        log.info("Ended {} session(s) of user '{}'", ended, username);
    }
}
