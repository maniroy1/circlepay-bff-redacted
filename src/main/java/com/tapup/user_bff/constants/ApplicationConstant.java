package com.tapup.user_bff.constants;

import java.util.HashMap;
import java.util.Map;

public class ApplicationConstant {

//    public static final String PUBLIC_TOKEN = "REDACTED_PUBLIC_TOKEN";
//    public static final String PRIVATE_TOKEN = "REDACTED_PRIVATE_TOKEN";

    public static final String PUBLIC_TOKEN = "REDACTED_PUBLIC_TOKEN";
    public static final String PRIVATE_TOKEN = "REDACTED_PRIVATE_TOKEN";


    public static final String TRANSACTION_PAUSED_MESSAGE = "Transaction paused by user";
    public static final String FAILED_TO_REQUEST_PAYMENT = "Failed to raise payment request";

    public static final String INTERNAL_ERROR_MESSAGE = "Error occurred.";

    public static final String USER_NOT_ACTIVE = "Account is deactivated. Please contact support for any query.";

    public static final Double CHARGE_LIMIT = 15000D;  // should be 15000D

    public static final Double NACH_CHARGE_LIMIT = 99999D;  // should be 1000000D

    public static final String SOCIETY_CATEGORY = "Society";

    public static final String BBPS_SYSTEM_PHONE = "9000000000";

    public static final Map<String, String> CATEGORY_MAP = Map.of
            ("Gym/Fitness centre", "pre-paid",
            "Wholesaler", "post-paid",
            "Society", "pre-paid",
            "Other", "post-paid");


    public static final Map<String, Integer> DURATION_MAP = Map.of(
            "daily", 1,
            "weekly", 7,
            "monthly", 30,
            "quarterly", 90,
            "halfYearly", 180,
            "yearly", 365
    );

    public static final String DAILY_SUBSCRIPTION_CODE = "daily";
    public static final String WEEKLY_SUBSCRIPTION_CODE = "weekly";
    public static final String MONTHLY_SUBSCRIPTION_CODE = "monthly";
    public static final String QUARTERLY_SUBSCRIPTION_CODE = "quarterly";
    public static final String HALFYEARLY_SUBSCRIPTION_CODE = "halfYearly";
    public static final String YEARLY_SUBSCRIPTION_CODE = "yearly";

    public static final double BONUS_REPAYMENT_THRESHOLD = 0.75;

    public static final Map<String, String> URL_CONSTANTS = createUrlConstantsMap();
    
    private static Map<String, String> createUrlConstantsMap() {
        Map<String, String> urlConstants = new HashMap<>();
        
        // Authentication
        urlConstants.put("/auth/email/Otp", "EMAIL_OTP_SEND");
        urlConstants.put("/auth/verify/email/Otp", "EMAIL_OTP_VERIFY");
        urlConstants.put("/auth/sendOtp", "SMS_OTP_SEND");
        urlConstants.put("/auth/verifyOtp", "SMS_OTP_VERIFY");
        urlConstants.put("/auth/getByReference", "GET_USER_BY_REFERENCE");
        urlConstants.put("/auth/account/login", "ADMIN_LOGIN");
        
        // Business Access (Admin) APIs
        urlConstants.put("/businessAccess/sendOtp", "ADMIN_SEND_OTP");
        urlConstants.put("/businessAccess/verifyOtp", "ADMIN_VERIFY_OTP");
        urlConstants.put("/businessAccess/user-roles/get", "ADMIN_GET_USER_ROLES");
        urlConstants.put("/businessAccess/users/get", "ADMIN_GET_USERS_BY_OWNER");
        urlConstants.put("/businessAccess/transactions/get", "ADMIN_TRANSACTIONS_GET");
        urlConstants.put("/businessAccess/updateUserStatus", "ADMIN_UPDATE_USER_STATUS");
        urlConstants.put("/businessAccess/user/add", "ADMIN_ADD_USER");
        urlConstants.put("/businessAccess/settings/upsert", "ADMIN_UPSERT_USER_SETTINGS");
        urlConstants.put("/businessAccess/user/remove", "ADMIN_REMOVE_USER");

        // User Management
        urlConstants.put("/user/updatePartialKyc", "UPDATE_PARTIAL_KYC");
        urlConstants.put("/user/getByPhoneNumber", "GET_USER_BY_PHONE");
        urlConstants.put("/user/getMyDetails", "GET_USER_DETAILS");
        urlConstants.put("/user/masterCategories", "GET_MASTER_CATEGORIES");
        urlConstants.put("/user/createUserQrMap", "CREATE_USER_QR_MAP");
        urlConstants.put("/user/createUserQrMapImage", "CREATE_USER_QR_IMAGE");
        urlConstants.put("/user/createFcmToken", "CREATE_FCM_TOKEN");
        urlConstants.put("/user/bill-categories", "GET_BILL_CATEGORIES");
        urlConstants.put("/user/utility-bill-attributes", "GET_UTILITY_BILL_ATTRIBUTES");
        urlConstants.put("/user/bonuses-by-statuses", "GET_USER_BONUSES");
        urlConstants.put("/user/scratchBonus", "SCRATCH_BONUS");
        
        // Payment Management
        urlConstants.put("/payment/createSchedule", "CREATE_PAYMENT_SCHEDULE");
        urlConstants.put("/payment/createNewSchedule", "CREATE_NEW_PAYMENT_SCHEDULE");
        urlConstants.put("/payment/createNewScheduleDecentro", "CREATE_DECENTRO_SCHEDULE");
        urlConstants.put("/payment/createReceiveSchedule", "CREATE_RECEIVE_SCHEDULE");
        urlConstants.put("/payment/createQrRedirectSchedule", "CREATE_QR_REDIRECT_SCHEDULE");
        urlConstants.put("/payment/createTempSchedule", "CREATE_TEMP_SCHEDULE");
        urlConstants.put("/payment/testPay", "TEST_PAYMENT");
        
        // Transaction Management
        urlConstants.put("/transactions", "GET_TRANSACTIONS");
        urlConstants.put("/transactions/getBy", "GET_TRANSACTION_BY_ID");
        urlConstants.put("/transactions/recentCollectUsers", "GET_RECENT_COLLECT_USERS");
        urlConstants.put("/transactions/recentTransactionUsers", "GET_RECENT_TRANSACTION_USERS");
        urlConstants.put("/transactions/cancelSubscription", "CANCEL_SUBSCRIPTION");
        urlConstants.put("/transactions/cashClosure", "CASH_CLOSURE");
        urlConstants.put("/transactions/cancelTransaction", "CANCEL_TRANSACTION");
        
        // Society Management
        urlConstants.put("/society/details", "GET_SOCIETY_DETAILS");
        urlConstants.put("/society/payment/details", "GET_SOCIETY_PAYMENT_DETAILS");
        urlConstants.put("/society/payment/download", "DOWNLOAD_PAYMENT_REPORT");
        urlConstants.put("/society/residents/download", "DOWNLOAD_RESIDENTS_REPORT");
        urlConstants.put("/society/blocks/list", "GET_BLOCKS_LIST");
        urlConstants.put("/society/flats/list", "GET_FLATS_LIST");
        urlConstants.put("/society/getAllPaymentDetails", "GET_ALL_PAYMENT_DETAILS");
        urlConstants.put("/society/getFlatDetails", "GET_FLAT_DETAILS");
        urlConstants.put("/society/getInvitedUsers", "GET_INVITED_USERS");
        urlConstants.put("/society/getOnboardedUsers", "GET_ONBOARDED_USERS");
        urlConstants.put("/society/getRecentPayments", "GET_RECENT_PAYMENTS");
        urlConstants.put("/society/getQuickStats", "GET_QUICK_STATS");
        urlConstants.put("/society/getWeeklyPayments", "GET_WEEKLY_PAYMENTS");
        urlConstants.put("/society/getMonthlyPayments", "GET_MONTHLY_PAYMENTS");
        urlConstants.put("/society/inviteUser", "INVITE_USER");
        urlConstants.put("/society/registerUser", "REGISTER_USER");
        urlConstants.put("/society/updateUserFlat", "UPDATE_USER_FLAT");
        urlConstants.put("/society/updateFlatDetails", "UPDATE_FLAT_DETAILS");
        urlConstants.put("/society/deleteInvitedUser", "DELETE_INVITED_USER");
        urlConstants.put("/society/sendBillNotification", "SEND_BILL_NOTIFICATION");
        urlConstants.put("/society/sendBillNotificationByFlatId", "SEND_BILL_NOTIFICATION_BY_FLAT");
        urlConstants.put("/society/sendBillNotificationToAll", "SEND_BILL_NOTIFICATION_TO_ALL");
        
        // Webhook Management
        urlConstants.put("/webhook/cashFreeSubscription", "CASHFREE_SUBSCRIPTION_WEBHOOK");
        urlConstants.put("/webhook/cashFreeSubscriptionStatus", "CASHFREE_STATUS_WEBHOOK");
        urlConstants.put("/webhook/cashFreeSubscriptionDetails", "CASHFREE_DETAILS_WEBHOOK");
        
        // Additional APIs
        urlConstants.put("/api/v1/setu/categories", "GET_SETU_CATEGORIES");
        urlConstants.put("/api/v1/setu/billers", "GET_SETU_BILLERS");
        urlConstants.put("/api/v1/gmail/integrate-email", "GMAIL_INTEGRATION");
        urlConstants.put("/api/v1/gmail/oauth2/callback", "GMAIL_OAUTH_CALLBACK");
        urlConstants.put("/api/v1/bills/parse", "PARSE_BILL");
        urlConstants.put("/api/v1/utility-bills/types", "UTILITY_BILL_TYPES");
        urlConstants.put("/api/v1/partner-programs", "PARTNER_PROGRAMS");
        urlConstants.put("/push/notifications/send", "SEND_PUSH_NOTIFICATION");
        urlConstants.put("/ping/v3", "PING_ENDPOINT");
        
        return urlConstants;
    }

}
