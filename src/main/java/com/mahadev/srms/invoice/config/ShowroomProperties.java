package com.mahadev.srms.invoice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The seller block printed on every invoice (srms.showroom.* in application.properties). */
@ConfigurationProperties("srms.showroom")
public record ShowroomProperties(String name, String address, String phone, String email, String gstin,
                                 String state, String stateCode) {

    public ShowroomProperties {
        name = orDefault(name, "Mahadev Electrical Vehicles");
        address = orDefault(address, "Showroom address not set");
        phone = orDefault(phone, "");
        email = orDefault(email, "");
        gstin = orDefault(gstin, "");
        state = orDefault(state, "Madhya Pradesh");
        stateCode = orDefault(stateCode, "23");
    }

    private static String orDefault(String value, String fallback) {
        return value == null ? fallback : value;
    }
}
