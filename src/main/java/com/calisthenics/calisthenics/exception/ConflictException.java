package com.calisthenics.calisthenics.exception;

public class ConflictException extends RuntimeException {

    private final String code;

    public ConflictException(String msg) {
        this(ErrorCodes.CONFLICT, msg);
    }

    public ConflictException(String code, String msg) {
        super(msg);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
