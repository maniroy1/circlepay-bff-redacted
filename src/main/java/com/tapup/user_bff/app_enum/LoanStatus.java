package com.tapup.user_bff.app_enum;

public enum LoanStatus {
    INITIALIZED,
    READY,  // In case of bill type setup
    ACTIVE,
    CANCELLED,
    FAILED,
    PAUSED,
    PAID,
    EXPIRED,
    SETTLED
}
