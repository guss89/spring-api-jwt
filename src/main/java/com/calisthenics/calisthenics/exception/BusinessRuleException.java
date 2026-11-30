package com.calisthenics.calisthenics.exception;

/**
 * Regla de negocio incumplida (400). Extiende IllegalArgumentException para que
 * siga respondiéndose igual, pero aporta un código de error para el front.
 */
public class BusinessRuleException extends IllegalArgumentException {

    private final String code;

    public BusinessRuleException(String code, String msg) {
        super(msg);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
