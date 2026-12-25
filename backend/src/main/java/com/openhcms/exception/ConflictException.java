package com.openhcms.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends OpenHcmsException {
    public ConflictException(String message) {
        super(ErrorCode.CONFLICT, HttpStatus.CONFLICT, message);
    }
}
