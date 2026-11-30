package com.calisthenics.calisthenics.exception;

/** Códigos de error estables que el front usa para decidir qué mostrar. */
public final class ErrorCodes {

    public static final String FORBIDDEN = "FORBIDDEN";
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String CLIENT_PROFILE_MISSING = "CLIENT_PROFILE_MISSING";
    public static final String USERNAME_ALREADY_TAKEN = "USERNAME_ALREADY_TAKEN";
    public static final String EMAIL_ALREADY_REGISTERED = "EMAIL_ALREADY_REGISTERED";
    public static final String CONFLICT = "CONFLICT";
    public static final String MEMBERSHIP_HAS_PAYMENTS = "MEMBERSHIP_HAS_PAYMENTS";
    public static final String MEMBERSHIP_ALREADY_ACTIVE = "MEMBERSHIP_ALREADY_ACTIVE";
    public static final String ROUTINE_TARGET_NOT_CLIENT = "ROUTINE_TARGET_NOT_CLIENT";
    public static final String ADMIN_SELF_DEACTIVATE = "ADMIN_SELF_DEACTIVATE";
    public static final String ADMIN_SELF_DEMOTE = "ADMIN_SELF_DEMOTE";
    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String ROLE_NOT_CLIENT = "ROLE_NOT_CLIENT";
    public static final String ROLE_NOT_COACH = "ROLE_NOT_COACH";
    public static final String PAYMENT_MEMBERSHIP_MISMATCH = "PAYMENT_MEMBERSHIP_MISMATCH";
    public static final String CURRENCY_MISMATCH = "CURRENCY_MISMATCH";
    public static final String INVALID_PARAMETER = "INVALID_PARAMETER";
    public static final String BUSINESS_RULE = "BUSINESS_RULE";

    private ErrorCodes() {
    }
}
