package com.openhcms.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends OpenHcmsException {
    public UnauthorizedException(String message) {
        super(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, message);
    }
}
