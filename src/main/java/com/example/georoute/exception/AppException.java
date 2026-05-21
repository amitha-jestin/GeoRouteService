package com.example.georoute.exception;

import org.springframework.http.HttpStatus;

public class AppException extends RuntimeException {

    private final ErrorCode errorCode;
    private final HttpStatus httpStatus;


    public AppException(ErrorCode errorCode,HttpStatus status, String message) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = status;

    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

}
