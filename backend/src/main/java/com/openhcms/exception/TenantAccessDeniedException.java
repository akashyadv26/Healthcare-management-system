package com.openhcms.exception;

import org.springframework.http.HttpStatus;

public class TenantAccessDeniedException extends OpenHcmsException {
    public TenantAccessDeniedException(String message) {
        super(ErrorCode.FORBIDDEN, HttpStatus.FORBIDDEN, message);
    }
}
