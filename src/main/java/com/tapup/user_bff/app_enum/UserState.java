package com.tapup.user_bff.app_enum;

public enum UserState {
    NEW,
    KYC_PARTIALLY_COMPLETE,
    KYC_COMPLETE,
    INACTIVE
}

/*
 * NEW, KYC_PARTIALLY_COMPLETE and KYC_COMPLETE can be considered as active with different behavior
 * INACTIVE state is inactive
 */
