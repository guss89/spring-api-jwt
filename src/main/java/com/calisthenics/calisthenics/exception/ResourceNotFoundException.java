package com.calisthenics.calisthenics.exception;


import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException  extends RuntimeException{

    private final String code;

    public ResourceNotFoundException(String msg){
        this(ErrorCodes.NOT_FOUND, msg);
    }

    public ResourceNotFoundException(String code, String msg){
        super(msg);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
