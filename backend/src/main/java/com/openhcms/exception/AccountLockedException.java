package com.openhcms.exception;

import org.springframework.http.HttpStatus;

public class AccountLockedException extends OpenHcmsException {
    public AccountLockedException(String message) {
        super(ErrorCode.ACCOUNT_LOCKED, HttpStatus.LOCKED, message);
    }
}
