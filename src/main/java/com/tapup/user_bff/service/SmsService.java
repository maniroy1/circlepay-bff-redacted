package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.otp.Msg91OtpRecipients;
import com.tapup.user_bff.dto.otp.Msg91OtpResponse;
import com.tapup.user_bff.dto.otp.Msg91Request;
import com.tapup.user_bff.dto.sms.mandateApprovedSupplier.MandateApprovedSupplierRequest;
import com.tapup.user_bff.dto.sms.paymentPaidSupplier.PaymentPaidSupplierRecipients;
import com.tapup.user_bff.dto.sms.paymentPaidSupplier.PaymentPaidSupplierRequest;
import com.tapup.user_bff.dto.sms.mandateCreationBuyer.MandateCreationBuyerRecipients;
import com.tapup.user_bff.dto.sms.mandateCreationBuyer.MandateCreationBuyerRequest;
import com.tapup.user_bff.dto.sms.mandateApprovedMerchant.MandateApprovedMerchantRecipients;
import com.tapup.user_bff.dto.sms.mandateApprovedMerchant.MandateApprovedMerchantRequest;
import com.tapup.user_bff.dto.sms.mandateApprovedSupplier.MandateApprovedSupplierRecipients;
import com.tapup.user_bff.dto.sms.paymentSettledSupplierOwner.PaymentSettledSupplierOwnerRecipients;
import com.tapup.user_bff.dto.sms.paymentSettledSupplierOwner.PaymentSettledSupplierOwnerRequest;
import com.tapup.user_bff.dto.sms.paymentFailedFirstTimeMerchant.PaymentFailedFirstTimeMerchantRecipients;
import com.tapup.user_bff.dto.sms.paymentFailedFirstTimeMerchant.PaymentFailedFirstTimeMerchantRequest;
import com.tapup.user_bff.dto.sms.paymentFailedFirstTimeSupplier.PaymentFailedFirstTimeSupplierRecipients;
import com.tapup.user_bff.dto.sms.paymentFailedFirstTimeSupplier.PaymentFailedFirstTimeSupplierRequest;
import com.tapup.user_bff.dto.sms.paymentFailedSecondTimeSupplier.PaymentFailedSecondTimeSupplierRecipients;
import com.tapup.user_bff.dto.sms.paymentFailedSecondTimeSupplier.PaymentFailedSecondTimeSupplierRequest;
import com.tapup.user_bff.dto.sms.paymentFailedSecondTimeMerchant.PaymentFailedSecondTimeMerchantRecipients;
import com.tapup.user_bff.dto.sms.paymentFailedSecondTimeMerchant.PaymentFailedSecondTimeMerchantRequest;
import com.tapup.user_bff.dto.sms.mandateCancelledByMerchantTpapMerchant.MandateCancelledByMerchantTpapMerchantRecipients;
import com.tapup.user_bff.dto.sms.mandateCancelledByMerchantTpapMerchant.MandateCancelledByMerchantTpapMerchantRequest;
import com.tapup.user_bff.dto.sms.mandateCancelledByMerchantTpapSupplier.MandateCancelledByMerchantTpapSupplierRecipients;
import com.tapup.user_bff.dto.sms.mandateCancelledByMerchantTpapSupplier.MandateCancelledByMerchantTpapSupplierRequest;
import com.tapup.user_bff.dto.sms.scheduleUpdatedSupplier.ScheduleUpdatedSupplierRecipients;
import com.tapup.user_bff.dto.sms.scheduleUpdatedSupplier.ScheduleUpdatedSupplierRequest;
import com.tapup.user_bff.dto.sms.scheduleUpdatedMerchant.ScheduleUpdatedMerchantRecipients;
import com.tapup.user_bff.dto.sms.scheduleUpdatedMerchant.ScheduleUpdatedMerchantRequest;
import com.tapup.user_bff.dto.sms.mandatePausedSupplier.MandatePausedSupplierRecipients;
import com.tapup.user_bff.dto.sms.mandatePausedSupplier.MandatePausedSupplierRequest;
import com.tapup.user_bff.dto.sms.preDebitMerchant.PreDebitMerchantRecipients;
import com.tapup.user_bff.dto.sms.preDebitMerchant.PreDebitMerchantRequest;
import com.tapup.user_bff.dto.sms.mandateSettledByCashSupplier.MandateSettledByCashSupplierRecipients;
import com.tapup.user_bff.dto.sms.mandateSettledByCashSupplier.MandateSettledByCashSupplierRequest;
import com.tapup.user_bff.dto.sms.mandateSettledByCashMerchant.MandateSettledByCashMerchantRecipients;
import com.tapup.user_bff.dto.sms.mandateSettledByCashMerchant.MandateSettledByCashMerchantRequest;
import com.tapup.user_bff.dto.sms.cashback.CashbackRecipients;
import com.tapup.user_bff.dto.sms.cashback.CashbackRequest;
import com.tapup.user_bff.dto.sms.paymentPaidMerchant.PaymentPaidMerchantRecipients;
import com.tapup.user_bff.dto.sms.paymentPaidMerchant.PaymentPaidMerchantRequest;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class SmsService {

    private final HttpService httpService;

    @Autowired
    public SmsService(HttpService httpService) {
        this.httpService = httpService;
    }

    public boolean otpSms(String phoneNumber, String otp) {
        try {
            log.info("SMS_otpSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String url = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for OTP SMS (keeping it local to this function as requested)
            String templateId = "REDACTED_TEMPLATE_ID";

            Msg91OtpRecipients recipients = Msg91OtpRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(phoneNumber)
                    .var2(otp)
                    .build();

            List<Msg91OtpRecipients> msg91OtpRecipientsList = new ArrayList<>();
            msg91OtpRecipientsList.add(recipients);

            Msg91Request msg91Request = Msg91Request.builder()
                    .realTimeResponse("1")
                    .recipients(msg91OtpRecipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse msg91OtpResponse = httpService.executePost(url, headers,
                    msg91Request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = msg91OtpResponse != null && 
                            msg91OtpResponse.getType() != null && 
                            msg91OtpResponse.getType().equalsIgnoreCase("success");
            
            log.info("SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_otpSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean paymentPaidSupplierSms(String phoneNumber, BigDecimal amount, String payerName) {
        try {
            log.info("SMS_paymentPaidSupplierSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String url = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for payment notification SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            PaymentPaidSupplierRecipients recipients = PaymentPaidSupplierRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1("CirlePay")
                    .var2(String.valueOf(amount))
                    .var3(payerName)
                    .build();

            List<PaymentPaidSupplierRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            PaymentPaidSupplierRequest request = PaymentPaidSupplierRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(url, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Payment notification SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_paymentPaidSupplierSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean paymentPaidMerchantSms(String phoneNumber, BigDecimal amount, String lenderOwnerBusinessName, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_paymentPaidMerchantSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for payment paid merchant SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            PaymentPaidMerchantRecipients recipients = PaymentPaidMerchantRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(lenderOwnerBusinessName)
                    .var3(appUrl)
                    .build();

            List<PaymentPaidMerchantRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            PaymentPaidMerchantRequest request = PaymentPaidMerchantRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Payment paid merchant SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_paymentPaidMerchantSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean mandateCreationBuyerSms(String phoneNumber, BigDecimal amount, String ownerBusinessName, LocalDate paymentDate, String url) {
        if (url == null || url.trim().isEmpty()) {
            url = "circlepay.in";
        }
        try {
            log.info("SMS_mandateCreationBuyerSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for mandate creation SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            // Format payment date (dd-mm-yyyy format)
            String formattedDate = paymentDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

            MandateCreationBuyerRecipients recipients = MandateCreationBuyerRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(ownerBusinessName)
                    .var3(formattedDate)
                    .var4(url)
                    .build();

            List<MandateCreationBuyerRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            MandateCreationBuyerRequest request = MandateCreationBuyerRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Mandate creation SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_mandateCreationBuyerSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean mandateApprovedMerchantSms(String phoneNumber, BigDecimal amount, String supplierOwnerBusinessName, LocalDate paymentDate, String url) {
        if (url == null || url.trim().isEmpty()) {
            url = "circlepay.in";
        }
        try {
            log.info("SMS_mandateApprovedMerchantSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for mandate approved SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            // Format payment date (dd-mm-yyyy format)
            String formattedDate = paymentDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

            MandateApprovedMerchantRecipients recipients = MandateApprovedMerchantRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(supplierOwnerBusinessName)
                    .var3(formattedDate)
                    .var4(url)
                    .build();

            List<MandateApprovedMerchantRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            MandateApprovedMerchantRequest request = MandateApprovedMerchantRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Mandate approved SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_mandateApprovedMerchantSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean mandateApprovedSupplierSms(String phoneNumber, String buyerBusinessName, BigDecimal amount, LocalDate paymentDate, String url) {
        if (url == null || url.trim().isEmpty()) {
            url = "circlepay.in";
        }
        try {
            log.info("SMS_mandateApprovedSupplierSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for mandate approved supplier SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            // Format payment date (dd-mm-yyyy format)
            String formattedDate = paymentDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

            MandateApprovedSupplierRecipients recipients = MandateApprovedSupplierRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(buyerBusinessName)
                    .var2(String.valueOf(amount))
                    .var3(formattedDate)
                    .var4(url)
                    .build();

            List<MandateApprovedSupplierRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            MandateApprovedSupplierRequest request = MandateApprovedSupplierRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Mandate approved supplier SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_mandateApprovedSupplierSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean paymentSettledSupplierOwnerSms(String phoneNumber, BigDecimal totalAmount, String accountNumber, String url) {
        if (url == null || url.trim().isEmpty()) {
            url = "circlepay.in";
        }
        try {
            log.info("SMS_paymentSettledSupplierOwnerSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for payment settled SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            PaymentSettledSupplierOwnerRecipients recipients = PaymentSettledSupplierOwnerRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(totalAmount))
                    .var2(accountNumber)
                    .var3("CIRCLEPAY")
                    .var4(url)
                    .build();

            List<PaymentSettledSupplierOwnerRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            PaymentSettledSupplierOwnerRequest request = PaymentSettledSupplierOwnerRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Payment settled SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_paymentSettledSupplierOwnerSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean paymentFailedFirstTimeMerchantSms(String phoneNumber, BigDecimal amount, String supplierBusinessOwnerName, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_paymentFailedFirstTimeMerchantSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for payment failed first time SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            PaymentFailedFirstTimeMerchantRecipients recipients = PaymentFailedFirstTimeMerchantRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(supplierBusinessOwnerName)
                    .var3(appUrl)
                    .build();

            List<PaymentFailedFirstTimeMerchantRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            PaymentFailedFirstTimeMerchantRequest request = PaymentFailedFirstTimeMerchantRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Payment failed first time SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_paymentFailedFirstTimeMerchantSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean paymentFailedFirstTimeSupplierSms(String phoneNumber, BigDecimal amount, String businessOwnerName, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_paymentFailedFirstTimeSupplierSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for payment failed first time supplier SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            PaymentFailedFirstTimeSupplierRecipients recipients = PaymentFailedFirstTimeSupplierRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(businessOwnerName)
                    .var3(appUrl)
                    .build();

            List<PaymentFailedFirstTimeSupplierRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            PaymentFailedFirstTimeSupplierRequest request = PaymentFailedFirstTimeSupplierRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Payment failed first time supplier SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_paymentFailedFirstTimeSupplierSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean paymentFailedSecondTimeSupplierSms(String phoneNumber, BigDecimal amount, String borrowerBusinessName, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_paymentFailedSecondTimeSupplierSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for payment failed second time supplier SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            PaymentFailedSecondTimeSupplierRecipients recipients = PaymentFailedSecondTimeSupplierRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(borrowerBusinessName)
                    .var3(appUrl)
                    .build();

            List<PaymentFailedSecondTimeSupplierRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            PaymentFailedSecondTimeSupplierRequest request = PaymentFailedSecondTimeSupplierRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Payment failed second time supplier SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_paymentFailedSecondTimeSupplierSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean paymentFailedSecondTimeMerchantSms(String phoneNumber, BigDecimal amount, String lenderOwnerBusinessName, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_paymentFailedSecondTimeMerchantSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for payment failed second time merchant SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            PaymentFailedSecondTimeMerchantRecipients recipients = PaymentFailedSecondTimeMerchantRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(lenderOwnerBusinessName)
                    .var3(appUrl)
                    .build();

            List<PaymentFailedSecondTimeMerchantRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            PaymentFailedSecondTimeMerchantRequest request = PaymentFailedSecondTimeMerchantRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Payment failed second time merchant SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_paymentFailedSecondTimeMerchantSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean mandateCancelledByMerchantTpapMerchantSms(String phoneNumber, String merchantBusinessName, BigDecimal amount, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_mandateCancelledByMerchantTpapMerchantSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for mandate cancelled by merchant SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            MandateCancelledByMerchantTpapMerchantRecipients recipients = MandateCancelledByMerchantTpapMerchantRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(merchantBusinessName)
                    .var2(String.valueOf(amount))
                    .var3(appUrl)
                    .build();

            List<MandateCancelledByMerchantTpapMerchantRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            MandateCancelledByMerchantTpapMerchantRequest request = MandateCancelledByMerchantTpapMerchantRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Mandate cancelled by merchant SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_mandateCancelledByMerchantTpapMerchantSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean mandateCancelledByMerchantTpapSupplierSms(String phoneNumber, String merchantBusinessName, BigDecimal amount, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_mandateCancelledByMerchantTpapSupplierSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for mandate cancelled by merchant supplier SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            MandateCancelledByMerchantTpapSupplierRecipients recipients = MandateCancelledByMerchantTpapSupplierRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(merchantBusinessName)
                    .var2(String.valueOf(amount))
                    .var3(appUrl)
                    .build();

            List<MandateCancelledByMerchantTpapSupplierRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            MandateCancelledByMerchantTpapSupplierRequest request = MandateCancelledByMerchantTpapSupplierRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Mandate cancelled by merchant supplier SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_mandateCancelledByMerchantTpapSupplierSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean scheduleUpdatedSupplierSms(String phoneNumber, String borrowerBusinessName, BigDecimal amount, LocalDate scheduleDate, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_scheduleUpdatedSupplierSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for schedule updated supplier SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            // Format schedule date (dd-mm-yyyy format)
            String formattedDate = scheduleDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

            ScheduleUpdatedSupplierRecipients recipients = ScheduleUpdatedSupplierRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(borrowerBusinessName)
                    .var2(String.valueOf(amount))
                    .var3(formattedDate)
                    .var4(appUrl)
                    .build();

            List<ScheduleUpdatedSupplierRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            ScheduleUpdatedSupplierRequest request = ScheduleUpdatedSupplierRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Schedule updated supplier SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_scheduleUpdatedSupplierSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean scheduleUpdatedMerchantSms(String phoneNumber, String lenderOwnerBusinessName, BigDecimal amount, LocalDate scheduleDate, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_scheduleUpdatedMerchantSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for schedule updated merchant SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            // Format schedule date (dd-mm-yyyy format)
            String formattedDate = scheduleDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

            ScheduleUpdatedMerchantRecipients recipients = ScheduleUpdatedMerchantRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(lenderOwnerBusinessName)
                    .var2(String.valueOf(amount))
                    .var3(formattedDate)
                    .var4(appUrl)
                    .build();

            List<ScheduleUpdatedMerchantRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            ScheduleUpdatedMerchantRequest request = ScheduleUpdatedMerchantRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Schedule updated merchant SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_scheduleUpdatedMerchantSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean mandatePausedSupplierSms(String phoneNumber, String borrowerOwnerName, BigDecimal amount, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_mandatePausedSupplierSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for mandate paused supplier SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            MandatePausedSupplierRecipients recipients = MandatePausedSupplierRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(borrowerOwnerName)
                    .var2(String.valueOf(amount))
                    .var3(appUrl)
                    .build();

            List<MandatePausedSupplierRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            MandatePausedSupplierRequest request = MandatePausedSupplierRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Mandate paused supplier SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_mandatePausedSupplierSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean preDebitMerchantSms(String phoneNumber, BigDecimal amount, String lenderOwnerBusinessName, LocalDate date, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_preDebitMerchantSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for pre debit merchant SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            // Format date (dd-mm-yyyy format)
            String formattedDate = date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

            PreDebitMerchantRecipients recipients = PreDebitMerchantRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(lenderOwnerBusinessName)
                    .var3(formattedDate)
                    .var4(appUrl)
                    .build();

            List<PreDebitMerchantRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            PreDebitMerchantRequest request = PreDebitMerchantRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Pre debit merchant SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_preDebitMerchantSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean mandateSettledByCashSupplierSms(String phoneNumber, BigDecimal amount, String borrowerOwnerBusinessName, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_mandateSettledByCashSupplierSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for mandate settled by cash supplier SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            MandateSettledByCashSupplierRecipients recipients = MandateSettledByCashSupplierRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(String.valueOf(amount))
                    .var2(borrowerOwnerBusinessName)
                    .var3(appUrl)
                    .build();

            List<MandateSettledByCashSupplierRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            MandateSettledByCashSupplierRequest request = MandateSettledByCashSupplierRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Mandate settled by cash supplier SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_mandateSettledByCashSupplierSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean mandateSettledByCashMerchantSms(String phoneNumber, String supplierOwnerBusinessName, BigDecimal amount, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_mandateSettledByCashMerchantSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for mandate settled by cash merchant SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            MandateSettledByCashMerchantRecipients recipients = MandateSettledByCashMerchantRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(supplierOwnerBusinessName)
                    .var2(String.valueOf(amount))
                    .var3(appUrl)
                    .build();

            List<MandateSettledByCashMerchantRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            MandateSettledByCashMerchantRequest request = MandateSettledByCashMerchantRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Mandate settled by cash merchant SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_mandateSettledByCashMerchantSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }

    public boolean cashbackSms(String phoneNumber, String appUrl) {
        if (appUrl == null || appUrl.trim().isEmpty()) {
            appUrl = "circlepay.in";
        }
        try {
            log.info("SMS_cashbackSms - phone number: {}", phoneNumber);
            
            // Test phone number bypass
            if ("1234567890".equals(phoneNumber)) {
                log.info("Test phone number detected, skipping actual SMS send");
                return true;
            }

            String apiUrl = "https://control.msg91.com/api/v5/flow";
            Headers headers = new Headers.Builder()
                    .add("authkey", "REDACTED_MSG91_AUTH_KEY")
                    .add("accept", "application/json")
                    .add("content-type", "application/json")
                    .build();

            // Template ID for cashback SMS
            String templateId = "REDACTED_TEMPLATE_ID";

            CashbackRecipients recipients = CashbackRecipients.builder()
                    .mobiles("91" + phoneNumber)
                    .var1(appUrl)
                    .build();

            List<CashbackRecipients> recipientsList = new ArrayList<>();
            recipientsList.add(recipients);

            CashbackRequest request = CashbackRequest.builder()
                    .realTimeResponse("1")
                    .recipients(recipientsList)
                    .template_id(templateId)
                    .short_url("0")
                    .build();

            Msg91OtpResponse response = httpService.executePost(apiUrl, headers,
                    request, new TypeReference<Msg91OtpResponse>() {
                    });

            boolean success = response != null && 
                            response.getType() != null && 
                            response.getType().equalsIgnoreCase("success");
            
            log.info("Cashback SMS send result for phone {}: {}", phoneNumber, success ? "SUCCESS" : "FAILED");
            return success;

        } catch (Exception e) {
            log.error("ERROR_SMS_cashbackSms - phone number: {}", phoneNumber, e);
            return false;
        }
    }
}