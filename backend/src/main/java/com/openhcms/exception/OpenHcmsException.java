package com.openhcms.exception;

import org.springframework.http.HttpStatus;

public class OpenHcmsException extends RuntimeException {

    private final ErrorCode errorCode;
    private final HttpStatus status;

    public OpenHcmsException(ErrorCode errorCode, HttpStatus status, String message) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
