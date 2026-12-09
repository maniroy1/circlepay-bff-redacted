package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tapup.user_bff.app_enum.DecentroActionEnum;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.cashfree.request.CreateSubscriptionRequest;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CreateSubscriptionNewRequest;
import com.tapup.user_bff.dto.cashfree.response.CreateSubscriptionResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CancelTransactionResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CreateSubscriptionNewResponse;
import com.tapup.user_bff.dto.decentro.response.DecentroMandateResponse;
import com.tapup.user_bff.dto.request.NachConnectRequest;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.dto.request.ScheduleRequest;
import com.tapup.user_bff.model.DecentroTracker;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.dto.DiscountDescription;
import com.tapup.user_bff.model.dto.MembershipConfig;
import com.tapup.user_bff.model.dto.UserData;
import com.tapup.user_bff.model.mongo.SubscriptionDetails;
import com.tapup.user_bff.repository.DecentroTrackerRepository;
import com.tapup.user_bff.repository.InstallmentDiscountRepository;
import com.tapup.user_bff.utils.DiscountUtils;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.*;

import static com.tapup.user_bff.constants.ApplicationConstant.CHARGE_LIMIT;
import static com.tapup.user_bff.constants.ApplicationConstant.SOCIETY_CATEGORY;

@Slf4j
@Service
public class SubscriptionDetailsService {

    private final HttpService httpService;
    private final InstallmentDiscountRepository installmentDiscountRepository;

    @Value("${cashfree.createsubscription.url}")
    private String cashFreeCreateSubscriptionUrl;

    @Value("${cashfree.createsubscription.new.url}")
    private String cashFreeCreateSubscriptionNewUrl;

    @Value("${cashfree.client.id}")
    private String cashFreeClientId;

    @Value("${cashfree.client.secret}")
    private String cashFreeClientSecret;

    @Value("${cashfree.cancelsubscription.new.url}")
    private String cancelSubscriptionUrl;

    @Value("${decentro.urn}")
    private String decentroUrn;

    @Value("${decentro.mandate.create}")
    private String decentroMandateCreateUrl;

    @Value("${decentro.request.id}")
    private String decentroRequestId;

    @Value("${decentro.request.secret.key}")
    private String decentroRequestSecretKey;

    @Value("${decentro.mandate.manage}")
    private String decentroMandateManageUrl;


    private DiscountUtils discountUtils;

    private final DecentroTrackerRepository decentroTrackerRepository;

    private final EmailService emailService;


    public SubscriptionDetailsService(HttpService httpService,
                                      InstallmentDiscountRepository installmentDiscountRepository,
                                      DiscountUtils discountUtils,
                                      DecentroTrackerRepository decentroTrackerRepository,
                                      EmailService emailService) {
        this.httpService = httpService;
        this.installmentDiscountRepository = installmentDiscountRepository;
        this.discountUtils = discountUtils;
        this.decentroTrackerRepository = decentroTrackerRepository;
        this.emailService = emailService;
    }


    public SubscriptionDetails createCashfreeSubscription(ScheduleRequest scheduleRequest, User lender, User borrower, String planId) throws ApplicationException {

        String[] notificationChannels = {"SMS","EMAIL"};
        String returnUrl = "circlepay://redirect";

        if(!StringUtils.isEmpty(scheduleRequest.getEmail()))
            returnUrl = "https://www.circlepay.in/subscription";


        CreateSubscriptionRequest request = CreateSubscriptionRequest.builder()
                .subscriptionId(UUID.randomUUID().toString())
                .planId(planId)
                .customerName(lender.getFirstName() + " " + lender.getLastName())
                .customerEmail(lender.getEmail())
                .customerPhone(lender.getPhoneNumber())
                .returnUrl(returnUrl)
                .expiresOn("2030-01-01 09:00:00")
                .linkExpiry(300)
                .notificationChannels(notificationChannels)
                .refundAuthAmount(Boolean.TRUE)
                .build();

        String url = cashFreeCreateSubscriptionUrl;

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type","application/json");
        Headers headers = builder.build();

        CreateSubscriptionResponse response =  httpService.executePost(url, headers,
                request, new TypeReference<>() {
                });

        if(response == null || (!response.getMessage().equalsIgnoreCase("Subscription Created") ) )
            throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);


        SubscriptionDetails subscriptionDetails = SubscriptionDetails.builder()
                .cfSubscriptionId(String.valueOf(response.getData().getSubReferenceId()))
                .subscriptionId(request.getSubscriptionId())
                .authLink(response.getData().getAuthLink())
                .planId(planId)
                .paymentPartner(PartnerEnum.CASHFREE.name())
                .build();

        return subscriptionDetails;

    }


    public CancelTransactionResponse cancelCashFreeSubscription(String subscriptionRef) throws ApplicationException {

        String url = "";
        url = String.format(cancelSubscriptionUrl, subscriptionRef);

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type", "application/json");
        builder.add("x-api-version", "2023-08-01");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        CancelTransactionResponse response = httpService.executePost(url, headers,
                null, new TypeReference<>() {
                });
        return response;

    }

    public SubscriptionDetails createCashfreeNewSubscription(ScheduleRequest scheduleRequest, User lender, User borrower, String planId, Boolean isNach) throws ApplicationException, JsonProcessingException {

        String[] notificationChannels = {"SMS","EMAIL"};
        String[] paymentMethods = {"upi"};

        if(isNach)
            paymentMethods = new String[]{"enach"};

        String returnUrl = "circlepay://redirect";

        returnUrl = "circlepay://mandateRedirect";

        //returnUrl = "circlepay://gpayresponse?status=success";

        if(!StringUtils.isEmpty(scheduleRequest.getEmail()))
            returnUrl = "https://www.circlepay.in/subscription";

        CreateSubscriptionNewRequest.CustomerDetails customerDetails = new CreateSubscriptionNewRequest.CustomerDetails();

        if(!StringUtils.isEmpty(borrower.getEmail()))
            customerDetails.setCustomer_email(borrower.getEmail());
        else {
            Random random = new Random();
            String email = String.format("%04d", random.nextInt(10000));
            customerDetails.setCustomer_email(email + "@gmail.com");
        }

        // Generate 10-digit random phone number starting with "21"
        String randomPhoneNumber = "21" + String.format("%08d", (int)(Math.random() * 100000000));
        customerDetails.setCustomer_phone(randomPhoneNumber);

        String customerName = borrower.getFirstName();
        if(!StringUtils.isEmpty(borrower.getLastName()))
            customerName += " " + borrower.getLastName();

        customerDetails.setCustomer_name(customerName);

        CreateSubscriptionNewRequest.PlanDetails planDetails = new CreateSubscriptionNewRequest.PlanDetails();
        planDetails.setPlan_id(planId);

        CreateSubscriptionNewRequest.AuthorizationDetails authorizationDetails = new CreateSubscriptionNewRequest.AuthorizationDetails();


        // handle discount in first installment, in case of subscription, auth will have discount of first installment.
        Double authDiscount = 0D;

        if(discountUtils.isMembershipDiscount(scheduleRequest.getDiscountCode())) {
            ObjectMapper objectMapper = new ObjectMapper();
            UserData userDataRes = objectMapper.readValue(lender.getData(), UserData.class);

            for (MembershipConfig config : userDataRes.getMembershipConfigs()) {
                if (config.getCode().equals(scheduleRequest.getMembershipCode())) {
                    for(DiscountDescription discountDescription : config.getDiscountDescriptionList()) {
                        if(discountDescription.getName().equals(scheduleRequest.getDiscountCode())) {
                            for (Integer key : discountDescription.getInstallmentDiscount().keySet()) {
                                Double value = discountDescription.getInstallmentDiscount().get(key);
                                if(value != null && key == 1) {
                                    authDiscount = value;
                                }
                            }
                            break;
                        }
                    }
                    break;
                }
            }
        } else if(discountUtils.isRecurringDiscount(scheduleRequest.getDiscountCode())) {
            Double authAmount = scheduleRequest.getAmount().compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT : scheduleRequest.getAmount();
            authDiscount = discountUtils.calculateDiscountedAmount(lender.getPhoneNumber(), scheduleRequest.getDiscountCode(), authAmount);

        }

        log.info("createCashfreeNewSubscription Subscription auth discount : {} ", authDiscount);

        if (isNach == Boolean.FALSE) {
            if (scheduleRequest.getIsPostPaid() != null
                    && scheduleRequest.getIsPostPaid().equals(Boolean.FALSE)
                    && scheduleRequest.getAmount().compareTo(CHARGE_LIMIT) > 0) {
                authorizationDetails.setAuthorization_amount(CHARGE_LIMIT.intValue() - authDiscount.intValue());
            } else if (scheduleRequest.getIsPostPaid() != null
                    && scheduleRequest.getIsPostPaid().equals(Boolean.FALSE)
                    && scheduleRequest.getAmount().compareTo(CHARGE_LIMIT) < 0)
                authorizationDetails.setAuthorization_amount(scheduleRequest.getAmount().intValue() - authDiscount.intValue());
            else
                authorizationDetails.setAuthorization_amount(1);
        } else {
            authorizationDetails.setAuthorization_amount(0);
        }


        if(scheduleRequest.getStartDate() == null) {
            log.info("Payment Start date is not set, setting today's date...");
            scheduleRequest.setStartDate(LocalDate.now());
        }

        // we first payment is for society maintenance but date is selected for next month then don't charge maintenance fees instantly
        if(!scheduleRequest.getStartDate().equals(LocalDate.now())) {
            if(StringUtils.isNotEmpty(lender.getCategory()) && lender.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY) && !isNach)
                authorizationDetails.setAuthorization_amount(1);
        }

        //authorizationDetails.setAuthorization_amount_refund(Boolean.TRUE);
        authorizationDetails.setPayment_methods(paymentMethods);

        CreateSubscriptionNewRequest.SubscriptionMeta subscriptionMeta = new CreateSubscriptionNewRequest.SubscriptionMeta();
        subscriptionMeta.setReturn_url(returnUrl);
       // subscriptionMeta.setNotification_channel(notificationChannels);

        CreateSubscriptionNewRequest request = CreateSubscriptionNewRequest.builder()
                .customer_details(customerDetails)
                .plan_details(planDetails)
                .authorization_details(authorizationDetails)
                .subscription_meta(subscriptionMeta)
                .subscription_id(UUID.randomUUID().toString())
                .subscription_expiry_time("2054-01-01T10:20:12+05:30")
                .subscription_note("Subscription request from " + lender.getFirstName())
                .build();

        log.info("Create new subscription request : {} ", request.toString() );

        String url = cashFreeCreateSubscriptionNewUrl;

        Headers.Builder builder = new Headers.Builder();
        builder.add("x-api-version", "2023-08-01");
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type","application/json");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        CreateSubscriptionNewResponse response =  httpService.executePost(url, headers,
                request, new TypeReference<>() {
                });

        try {
            ObjectMapper mapper = new ObjectMapper();
            String responseJson = mapper.writeValueAsString(response);
            log.info("Create CashFree Subscription response JSON: {}", responseJson);
        } catch (JsonProcessingException e) {
            log.info("Create CashFree Subscription response : {}", response);
        }

        if(response == null || StringUtils.isEmpty(response.getSubscriptionStatus()) )
            throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);


        return SubscriptionDetails.builder()
                .cfSubscriptionId(response.getCfSubscriptionId())
                .subscriptionId(request.getSubscription_id())
                .planId(planId)
                .paymentPartner(PartnerEnum.CASHFREE.name())
                .subscriptionSessionId(response.getSubscriptionSessionId())
                .status("INITIALIZED")
                .build();
    }


    public SubscriptionDetails createDecentroNewSubscription(ScheduleRequest scheduleRequest, User lender, User borrower, String planId) throws ApplicationException, JsonProcessingException {

        String[] notificationChannels = {"SMS","EMAIL"};
        String[] paymentMethods = {"upi"};

        String returnUrl = "circlepay://redirect";

        returnUrl = "circlepay://mandateRedirect";

        if(scheduleRequest.getStartDate() == null) {
            log.info("Payment Start date is not set, setting today's date...");
            if(scheduleRequest.getTenorDays() != 1)
                scheduleRequest.setStartDate(LocalDate.now());
            else
                scheduleRequest.setStartDate(scheduleRequest.getFinalPaymentDate());
        }

        String decentroReferenceId = UUID.randomUUID().toString();
        boolean isQrRequested = Boolean.FALSE;
        boolean generate_psp_uri = Boolean.TRUE;
        if(StringUtils.isNotEmpty(scheduleRequest.getRequestType()) && scheduleRequest.getRequestType().equalsIgnoreCase("qrcode")) {
            isQrRequested = true;
            generate_psp_uri = false;
        }

        Double requestAmount = 0D;
        if(scheduleRequest.getAmount().compareTo(CHARGE_LIMIT) > 0)
            requestAmount = CHARGE_LIMIT;
        else
            requestAmount = scheduleRequest.getAmount();

        Map<String, Object> requestBody = new HashMap<>();
       // requestBody.put("redirect_url", "circlepay://mandateRedirect");
        requestBody.put("reference_id", decentroReferenceId);
        requestBody.put("consumer_urn", decentroUrn);
        //requestBody.put("mandate_name", lender.getBusinessName() + " mandate with " + scheduleRequest.getBorrowerBusinessName());
        requestBody.put("mandate_name", lender.getBusinessName() + " mandate with customer" );
        requestBody.put("amount", requestAmount);
        requestBody.put("frequency", "ASPRESENTED");
        requestBody.put("amount_rule", "MAX");
        requestBody.put("start_date", LocalDate.now().toString());
        requestBody.put("end_date", LocalDate.now().plusMonths(3).toString());
        requestBody.put("expiry_time", 1440);                       // expiration time set for 24 hours
        requestBody.put("purpose_message", "Payment Request");
        requestBody.put("generate_psp_uri", generate_psp_uri);
        requestBody.put("is_downpayment", false);                   // setting downpayment to false to avoid instant automatic deduction, it will be set to true below based on logic
        requestBody.put("is_collect_request", false);
        requestBody.put("is_block_funds", false);
        requestBody.put("is_revokable", true);
        requestBody.put("is_qr_requested", isQrRequested);
        requestBody.put("default_amount", 0);



        Double authDiscount = 0D;

        if(discountUtils.isMembershipDiscount(scheduleRequest.getDiscountCode())) {
            ObjectMapper objectMapper = new ObjectMapper();
            UserData userDataRes = objectMapper.readValue(lender.getData(), UserData.class);

            for (MembershipConfig config : userDataRes.getMembershipConfigs()) {
                if (config.getCode().equals(scheduleRequest.getMembershipCode())) {
                    for(DiscountDescription discountDescription : config.getDiscountDescriptionList()) {
                        if(discountDescription.getName().equals(scheduleRequest.getDiscountCode())) {
                            for (Integer key : discountDescription.getInstallmentDiscount().keySet()) {
                                Double value = discountDescription.getInstallmentDiscount().get(key);
                                if(value != null && key == 1) {
                                    authDiscount = value;
                                }
                            }
                            break;
                        }
                    }
                    break;
                }
            }
        } else if(discountUtils.isRecurringDiscount(scheduleRequest.getDiscountCode())) {
            Double authAmount = scheduleRequest.getAmount().compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT : scheduleRequest.getAmount();
            authDiscount = discountUtils.calculateDiscountedAmount(lender.getPhoneNumber(), scheduleRequest.getDiscountCode(), authAmount);

        }

        log.info("Subscription auth discount : {} ", authDiscount);

        if(scheduleRequest.getStartDate() != null &&  scheduleRequest.getStartDate().equals(LocalDate.now())) {
            // Loop over schedulePaymentDtos to find payment with today's date
            Double todayPaymentAmount = null;

            if (scheduleRequest.getSchedulePaymentDtos() != null && !scheduleRequest.getSchedulePaymentDtos().isEmpty()) {
                for (SchedulePaymentDto schedulePaymentDto : scheduleRequest.getSchedulePaymentDtos()) {
                    if (schedulePaymentDto.getPaymentDate() != null && schedulePaymentDto.getPaymentDate().equals(LocalDate.now())) {
                        todayPaymentAmount = schedulePaymentDto.getAmount();
                        break;
                    }
                }
            }
            


            
            // Use today's payment amount
            Double effectiveAmount = todayPaymentAmount;
            
            if (scheduleRequest.getIsPostPaid() != null
                    && scheduleRequest.getIsPostPaid().equals(Boolean.FALSE)
                    && effectiveAmount.compareTo(CHARGE_LIMIT) > 0
                    && authDiscount != 0D) {
                requestBody.put("default_amount", CHARGE_LIMIT.intValue() - authDiscount.intValue());
                requestBody.put("is_downpayment", false);
                requestBody.put("is_first_txn_amount",true);
            } else if (scheduleRequest.getIsPostPaid() != null
                    && scheduleRequest.getIsPostPaid().equals(Boolean.FALSE)
                    && effectiveAmount.compareTo(CHARGE_LIMIT) < 0
                    && authDiscount != 0D) {
                requestBody.put("default_amount", effectiveAmount.intValue() - authDiscount.intValue());
                requestBody.put("is_downpayment", false);
                requestBody.put("is_first_txn_amount",true);
            } else {
                double defaultAmount = 0D;
                if (effectiveAmount != null) {
                    if (effectiveAmount.compareTo(CHARGE_LIMIT) > 0)
                        defaultAmount = CHARGE_LIMIT;
                    else
                        defaultAmount = effectiveAmount;
                    requestBody.put("default_amount", (int) defaultAmount);
                    requestBody.put("is_downpayment", false);
                    requestBody.put("is_first_txn_amount",true);
                }
            }
        } else {
                // If no payment found for today's date, create a new entry with 1 rupee
                // Initialize schedulePaymentDtos list if null
                if (scheduleRequest.getSchedulePaymentDtos() == null) {
                    scheduleRequest.setSchedulePaymentDtos(new ArrayList<>());
                }

                // Create new SchedulePaymentDto for today with 1 rupee
                SchedulePaymentDto todayPayment = SchedulePaymentDto.builder()
                        .amount(1.0)
                        .paymentDate(LocalDate.now())
                        .updatedPaymentDate(null)
                        .createNextPayment(Boolean.FALSE)
                        .isTokenPayment(Boolean.TRUE)
                        .build();

                scheduleRequest.getSchedulePaymentDtos().add(todayPayment);
                double todayPaymentAmount = 1.0;

            requestBody.put("default_amount", (int) todayPaymentAmount);

            requestBody.put("is_downpayment", false);
            requestBody.put("is_first_txn_amount",true);

                log.info("Created new payment entry for today's date with amount: 1 rupee");

        }


        log.info("Create Decentro Subscription Request : {} ", requestBody );

        String url = decentroMandateCreateUrl;

        // Convert request body to JSON
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        String jsonRequest;
        try {
            jsonRequest = objectMapper.writeValueAsString(requestBody);
        } catch (Exception e) {
            throw new RuntimeException("Error converting request to JSON", e);
        }

        // Set headers
        HttpHeaders headers1 = new HttpHeaders();
        headers1.setContentType(MediaType.APPLICATION_JSON);
        headers1.setAccept(java.util.Collections.singletonList(MediaType.APPLICATION_JSON));
        headers1.set("client_id", decentroRequestId);
        headers1.set("client_secret", decentroRequestSecretKey);

        // Create HTTP entity
        HttpEntity<String> requestEntity = new HttpEntity<>(jsonRequest, headers1);


        DecentroTracker requestTracker = DecentroTracker.builder()
                .referenceId(decentroReferenceId)
                .decentroAction(DecentroActionEnum.MANDATE_CREATE_REQUEST.name())
                .data(jsonRequest)
                .build();
        decentroTrackerRepository.save(requestTracker);

        // Make the request
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<DecentroMandateResponse> response = null;

        try {
            response = restTemplate.exchange(decentroMandateCreateUrl, HttpMethod.POST, requestEntity, DecentroMandateResponse.class);
        } catch (HttpClientErrorException e) {
            String responseBody = new String(e.getResponseBodyAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
            log.error("Third-party API Error - URL: {}, Status: {}, Response Body: {}", decentroMandateCreateUrl, e.getStatusCode(), responseBody);
            log.error("Third-party API Error - Full Exception: ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Decentro Mandate Create API Error - " + e.getStatusCode(),
                e,
                "production-server-1",
                "Production",
                "SubscriptionDetailsService - createDecentroSubscription"
            );
            throw new ApplicationException("Error calling external API", HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (HttpServerErrorException e) {
            String responseBody = new String(e.getResponseBodyAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
            log.error("Third-party Server Error - URL: {}, Status: {}, Response Body: {}", decentroMandateCreateUrl, e.getStatusCode(), responseBody);
            log.error("Third-party Server Error - Full Exception: ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Decentro Mandate Create Server Error - " + e.getStatusCode(),
                e,
                "production-server-1",
                "Production",
                "SubscriptionDetailsService - createDecentroSubscription"
            );
            throw new ApplicationException("Error calling external API", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        // Print response
        System.out.println("Response Code: " + response.getStatusCode().value());
        System.out.println("Response Body: " + response.getBody());

        DecentroMandateResponse decentroMandateResponse = null;

        if(response.getStatusCode().value() == 200) {
            decentroMandateResponse = response.getBody();
            String jsonResponse;
            try {
                jsonResponse = objectMapper.writeValueAsString(decentroMandateResponse);
            } catch (Exception e) {
                throw new RuntimeException("Error converting request to JSON", e);
            }
            DecentroTracker responseTracker = DecentroTracker.builder()
                    .referenceId(decentroReferenceId)
                    .decentroTransactionId(response.getBody().getDecentroTxnId())
                    .decentroAction(DecentroActionEnum.MANDATE_CREATE_RESPONSE.name())
                    .data(jsonResponse)
                    .build();
            decentroTrackerRepository.save(responseTracker);
        }
        else
            throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);

        log.info("Create Decentro Subscription response : {}", response);

        return SubscriptionDetails.builder()
                .planId(planId)
                .paymentPartner(PartnerEnum.DECENTRO.name())
                .decentroReferenceId(decentroReferenceId)
                .decentroMandateId(decentroMandateResponse.getData().getMandateDetail().getDecentroMandateId())
                .decentroMandateLinks(decentroMandateResponse.getData().getMandateDetail().getMandateLinks())
                .decentroTransactionId(decentroMandateResponse.getDecentroTxnId())
                .status("INITIALIZED")
                .build();
    }

    public void cancelDecentroSubscription(String decentroMandateId, Long loanId) throws ApplicationException {
        String referenceId = UUID.randomUUID().toString();

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("action", "CANCEL");
        requestBody.put("decentro_mandate_id", decentroMandateId);
        requestBody.put("reference_id", referenceId);

        log.info("Cancel Decentro Subscription Request : {}", requestBody);

        // Convert request body to JSON
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        String jsonRequest;
        try {
            jsonRequest = objectMapper.writeValueAsString(requestBody);
        } catch (Exception e) {
            throw new RuntimeException("Error converting request to JSON", e);
        }

        // Set headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("client_id", decentroRequestId);
        headers.set("client_secret", decentroRequestSecretKey);

        // Create HTTP entity
        HttpEntity<String> requestEntity = new HttpEntity<>(jsonRequest, headers);

        // Track request
        DecentroTracker requestTracker = DecentroTracker.builder()
                .referenceId(referenceId)
                .decentroAction(DecentroActionEnum.MANDATE_CANCEL_REQUEST.name())
                .loanId(loanId)
                .data(jsonRequest)
                .build();
        decentroTrackerRepository.save(requestTracker);

        // Make the request
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<String> response = null;

        try {
            response = restTemplate.exchange(decentroMandateManageUrl, HttpMethod.POST, requestEntity, String.class);
        } catch (HttpClientErrorException e) {
            String responseBody = new String(e.getResponseBodyAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
            log.error("Third-party API Error - URL: {}, Status: {}, Response Body: {}", decentroMandateManageUrl, e.getStatusCode(), responseBody);
            log.error("Third-party API Error - Full Exception: ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Decentro Cancel Mandate API Error - " + e.getStatusCode(),
                e,
                "production-server-1",
                "Production",
                "SubscriptionDetailsService - cancelDecentroSubscription"
            );
            throw new ApplicationException("Error calling external API", HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (HttpServerErrorException e) {
            String responseBody = new String(e.getResponseBodyAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
            log.error("Third-party Server Error - URL: {}, Status: {}, Response Body: {}", decentroMandateManageUrl, e.getStatusCode(), responseBody);
            log.error("Third-party Server Error - Full Exception: ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Decentro Cancel Mandate Server Error - " + e.getStatusCode(),
                e,
                "production-server-1",
                "Production",
                "SubscriptionDetailsService - cancelDecentroSubscription"
            );
            throw new ApplicationException("Error calling external API", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        log.info("Cancel Decentro Subscription Response Code: {}", response.getStatusCode().value());
        log.info("Cancel Decentro Subscription Response Body: {}", response.getBody());

        DecentroTracker responseTracker = null;
        if (response.getStatusCode().value() != 200) {
            responseTracker = DecentroTracker.builder()
                    .referenceId(referenceId)
                    .decentroAction(DecentroActionEnum.MANDATE_CANCEL_RESPONSE.name())
                    .data(response.getBody())
                    .status("FAILED")
                    .build();
            decentroTrackerRepository.save(responseTracker);
            throw new ApplicationException("Failed to cancel Decentro subscription", HttpStatus.INTERNAL_SERVER_ERROR);
        } else {
            responseTracker = DecentroTracker.builder()
                    .referenceId(referenceId)
                    .decentroAction(DecentroActionEnum.MANDATE_CANCEL_RESPONSE.name())
                    .data(response.getBody())
                    .status("SUCCESS")
                    .build();
            decentroTrackerRepository.save(responseTracker);
        }
    }

    public SubscriptionDetails createCashfreeNachConnect(NachConnectRequest nachConnectRequest, User borrower, String planId, Boolean isNach) throws ApplicationException, JsonProcessingException {

        String[] notificationChannels = {"SMS","EMAIL"};
        String[] paymentMethods = {"upi"};

        if(isNach)
            paymentMethods = new String[]{"enach"};

        String returnUrl = "circlepay://redirect";

        returnUrl = "circlepay://mandateRedirect";

        //returnUrl = "circlepay://gpayresponse?status=success";

        if(!StringUtils.isEmpty(nachConnectRequest.getEmail()))
            returnUrl = "https://www.circlepay.in/subscription";

        CreateSubscriptionNewRequest.CustomerDetails customerDetails = new CreateSubscriptionNewRequest.CustomerDetails();

        if(!StringUtils.isEmpty(borrower.getEmail()))
            customerDetails.setCustomer_email(borrower.getEmail());
        else {
            Random random = new Random();
            String email = String.format("%04d", random.nextInt(10000));
            customerDetails.setCustomer_email(email + "@gmail.com");
        }

        // Generate 10-digit random phone number starting with "21"
        String randomPhoneNumber = "31" + String.format("%08d", (int)(Math.random() * 100000000));
        customerDetails.setCustomer_phone(randomPhoneNumber);

        String customerName = borrower.getFirstName();
        if(!StringUtils.isEmpty(borrower.getLastName()))
            customerName += " " + borrower.getLastName();

        customerDetails.setCustomer_name(customerName);

        CreateSubscriptionNewRequest.PlanDetails planDetails = new CreateSubscriptionNewRequest.PlanDetails();
        planDetails.setPlan_id(planId);

        CreateSubscriptionNewRequest.AuthorizationDetails authorizationDetails = new CreateSubscriptionNewRequest.AuthorizationDetails();

        //authorizationDetails.setAuthorization_amount_refund(Boolean.TRUE);
        authorizationDetails.setPayment_methods(paymentMethods);

        CreateSubscriptionNewRequest.SubscriptionMeta subscriptionMeta = new CreateSubscriptionNewRequest.SubscriptionMeta();
        subscriptionMeta.setReturn_url(returnUrl);
        // subscriptionMeta.setNotification_channel(notificationChannels);

        CreateSubscriptionNewRequest request = CreateSubscriptionNewRequest.builder()
                .customer_details(customerDetails)
                .plan_details(planDetails)
                .authorization_details(authorizationDetails)
                .subscription_meta(subscriptionMeta)
                .subscription_id(UUID.randomUUID().toString())
                .subscription_expiry_time("2054-01-01T10:20:12+05:30")
                .subscription_note("Subscription request from " + borrower.getFirstName())
                .build();

        try {
            ObjectMapper mapper = new ObjectMapper();
            String requestJson = mapper.writeValueAsString(request);
            log.info("Create new subscription request JSON: {}", requestJson);
        } catch (JsonProcessingException e) {
            log.info("Create new subscription request : {} ", request.toString());
        }

        String url = cashFreeCreateSubscriptionNewUrl;

        Headers.Builder builder = new Headers.Builder();
        builder.add("x-api-version", "2023-08-01");
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type","application/json");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        CreateSubscriptionNewResponse response =  httpService.executePost(url, headers,
                request, new TypeReference<>() {
                });

        try {
            ObjectMapper mapper = new ObjectMapper();
            String responseJson = mapper.writeValueAsString(response);
            log.info("Create CashFree Subscription response JSON: {}", responseJson);
        } catch (JsonProcessingException e) {
            log.info("Create CashFree Subscription response : {}", response);
        }

        if(response == null || StringUtils.isEmpty(response.getSubscriptionStatus()) )
            throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);


        return SubscriptionDetails.builder()
                .cfSubscriptionId(response.getCfSubscriptionId())
                .subscriptionId(request.getSubscription_id())
                .planId(planId)
                .paymentPartner(PartnerEnum.CASHFREE.name())
                .subscriptionSessionId(response.getSubscriptionSessionId())
                .status("INITIALIZED")
                .build();
    }

}
