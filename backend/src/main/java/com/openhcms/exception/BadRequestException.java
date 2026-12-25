package com.openhcms.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends OpenHcmsException {
    public BadRequestException(String message) {
        super(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, message);
    }
}
