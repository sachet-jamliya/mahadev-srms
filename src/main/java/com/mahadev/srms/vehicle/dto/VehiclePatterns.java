package com.mahadev.srms.vehicle.dto;

final class VehiclePatterns {

    /** Chassis / motor numbers: 5-30 letters or digits; spaces and hyphens between them are allowed and stripped before saving. */
    static final String IDENTITY = "^(?=(?:[ -]*[A-Za-z0-9]){5,30}[ -]*$)[A-Za-z0-9]+(?:[ -][A-Za-z0-9]+)*$";

    /** Indian registration, e.g. "MP09AB1234", "MP 09 AB 1234" or Bharat series "22BH1234AA". */
    static final String REGISTRATION = "^(?i)([A-Z]{2}[ -]?[0-9]{1,2}[ -]?[A-Z]{0,3}[ -]?[0-9]{1,4}|[0-9]{2}[ -]?BH[ -]?[0-9]{4}[ -]?[A-Z]{1,2})$";

    static final String REGISTRATION_MESSAGE = "must be a valid registration number, e.g. MP09AB1234";

    private VehiclePatterns() {
    }
}
