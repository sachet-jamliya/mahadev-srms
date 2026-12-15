package com.mahadev.srms.mail.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Sending of emails to customers (srms.mail.* in application.properties). The mail server itself is set with
 * spring.mail.* (MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD).
 *
 * @param enabled false = no mail is sent, each one is logged as SKIPPED (the default, for development and tests)
 * @param from    sender shown to the customer, e.g. "Mahadev Electrical Vehicles &lt;showroom@gmail.com&gt;"
 */
@ConfigurationProperties("srms.mail")
public record SrmsMailProperties(boolean enabled, String from) {

    public SrmsMailProperties {
        from = from == null ? "" : from.trim();
    }
}