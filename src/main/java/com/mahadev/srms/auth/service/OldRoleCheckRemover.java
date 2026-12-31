package com.mahadev.srms.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Databases created while ADMIN was the only role have a {@code CHECK (role = 'ADMIN')} on app_user, which
 * {@code ddl-auto=update} never changes; adding a SALES or MECHANIC login would fail. Drops such an outdated check.
 * Does nothing on newer databases.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OldRoleCheckRemover implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    @Override
    public void run(ApplicationArguments args) {
        String database = jdbc.execute((ConnectionCallback<String>) c -> c.getMetaData().getDatabaseProductName());
        if (!"MySQL".equalsIgnoreCase(database)) {
            return;
        }
        try {
            List<String> outdated = jdbc.queryForList("""
                    select cc.constraint_name
                    from information_schema.check_constraints cc
                    join information_schema.table_constraints tc
                      on tc.constraint_schema = cc.constraint_schema and tc.constraint_name = cc.constraint_name
                    where tc.constraint_schema = database() and tc.table_name = 'app_user'
                      and cc.check_clause like '%`role`%' and cc.check_clause not like '%MECHANIC%'""", String.class);
            for (String name : outdated) {
                jdbc.execute("alter table app_user drop check `" + name.replace("`", "``") + "`");
                log.info("Dropped the outdated role check {} on app_user", name);
            }
        } catch (DataAccessException ex) {
            // The owner can still log in and work; only adding staff logins would fail.
            log.error("Could not drop the outdated role check on app_user; adding staff logins will fail", ex);
        }
    }
}
