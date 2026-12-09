package com.tapup.user_bff.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.google.common.hash.Hashing;
import com.itextpdf.text.DocumentException;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.app_enum.RepaymentStatus;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.cashfree.request.RefundRequest;
import com.tapup.user_bff.dto.cashfree.response.RefundResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CancelSubscriptionResponse;
import com.tapup.user_bff.dto.phonepe.SubscriptionRequestObject;
import com.tapup.user_bff.dto.request.ping.RewardsRequest;
import com.tapup.user_bff.dto.response.ping.RewardsResponse;
import com.tapup.user_bff.model.RepaymentAttempts;
import com.tapup.user_bff.model.mongo.RefundDetails;
import com.tapup.user_bff.repository.RepaymentAttemptsRepository;
import com.tapup.user_bff.service.SocietyService;
import com.tapup.user_bff.utils.EmailService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@Slf4j
@RequestMapping("/ping")
public class PingController {

    private final HttpService httpService;

    @Autowired
    private HttpSession session;

    @Value("${cashfree.refund.url}")
    private String cashFreeRefundUrl;

    @Value("${cashfree.client.id}")
    private String cashFreeClientId;

    @Value("${cashfree.client.secret}")
    private String cashFreeClientSecret;

    @Value("${cashfree.cancelsubscription.new.url}")
    private String cancelSubscriptionUrl;

    private final RepaymentAttemptsRepository repaymentAttemptsRepository;

    private final EmailService emailService;

    private final SocietyService societyServicel;

    @Autowired
    public PingController(HttpService httpService, RepaymentAttemptsRepository repaymentAttemptsRepository, EmailService emailService, SocietyService societyServicel) {
        this.httpService = httpService;
        this.repaymentAttemptsRepository = repaymentAttemptsRepository;
        this.emailService = emailService;
        this.societyServicel = societyServicel;
    }


    @GetMapping(value = "/v3", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<String> ping() {

        int pageNumber = 0;
        int pageSize = 50;


        Sort sort = Sort.by(Sort.Order.desc("createdAt"));
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        log.info("today : {} , now : {} ",  today, now);

        Page<RepaymentAttempts> repaymentAttempts = repaymentAttemptsRepository.findByStatusAndScheduledOnAndPartner(today, now, RepaymentStatus.INITIATED.name(), PartnerEnum.DECENTRO.name(), pageable);

        log.info("data : ----- {} ", repaymentAttempts.getContent().size());


        return new ResponseEntity<>((HttpStatus.OK.getReasonPhrase()), HttpStatus.OK);
    }

    @Hidden
    @GetMapping(value = "/v1", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<String> pingWithAuth() {
        log.info("------------->>>>>>>>");
        log.info("ping api called by user id : {} ", session.getAttribute("id"));

        String emailSubject = "Payment Initiated by Flat 505" ;
        Map<String, Object> templateModel = new HashMap<>();
        templateModel.put("societyName", "Trump Towers");
        templateModel.put("residentName", "Akhilesh Khajuria");
        templateModel.put("flatNo", "505");
        templateModel.put("amount", 2500);
        templateModel.put("date", LocalDate.now());
        templateModel.put("dashboardLink", "https://business.circlepay.in/");

        try {
            emailService.sendEmailWithTemplate(
                    "developer@example.com",
                    emailSubject,
                    "payment-received",
                    templateModel,
                    null,
                    null
            );
        } catch (ApplicationException ex) {
            log.error("Error in sending payment received e-mail ", ex);
        }

        return new ResponseEntity<>((HttpStatus.OK.getReasonPhrase()), HttpStatus.OK);
    }

    @Hidden
    @GetMapping(value = "/v0", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<String> testPhonePeSubscription() throws ApplicationException {

        String merchantId = "REDACTED_PHONEPE_MERCHANT_ID";
        String saltKey = "REDACTED_PHONEPE_SALT_KEY";
        Integer saltIndex = 1;

        boolean shouldPublishEvents = true;
        //log.info("------>>>> {}", phonepeClient.validateVpa("test@upi"));


        String payload = "{\n" +
                "  \"merchantId\": \"REDACTED_PHONEPE_MERCHANT_ID\",\n" +
                "  \"merchantSubscriptionId\": \"MSUB123456789012345\",\n" +
                "  \"merchantUserId\": \"MU123456789\",\n" +
                "  \"authWorkflowType\": \"PENNY_DROP\",\n" +
                "  \"amountType\": \"FIXED\",\n" +
                "  \"amount\": 100,\n" +
                "  \"frequency\": \"MONTHLY\",\n" +
                "  \"recurringCount\": 12,\n" +
                "  \"mobileNumber\": \"9796458808\"\n" +
                "}\n";


        log.info("payload json : {} ", payload);

        String encodedString = Base64.getEncoder().encodeToString(payload.getBytes());

        log.info("Base 64 encoded string : {} ", encodedString);

        SubscriptionRequestObject requestObject = SubscriptionRequestObject
                .builder()
                .request(encodedString)
                .build();

        String input = encodedString+"/v3/recurring/subscription/create"+saltKey;

        String sha256hex = Hashing.sha256()
                .hashString(input, StandardCharsets.UTF_8)
                .toString();

        String headerVal = sha256hex+"###"+saltIndex;

        log.info("header val : {} ", headerVal);


        String url = "https://mercury-t2.phonepe.com/v3/recurring/subscription/create";
        //String url = "https://api.phonepe.com/apis/hermes/pg/v3/recurring/subscription/create";

        Headers.Builder builder = new Headers.Builder();
        builder.add("Content-Type", "application/json");
        builder.add("X-Verify",headerVal);
        Headers headers = builder.build();


        Object object = httpService.executePost(url, headers,
                requestObject, new TypeReference<>() {
                });

        log.info("---------- {} ", (String) object.toString());


        return new ResponseEntity<>((HttpStatus.OK.getReasonPhrase()), HttpStatus.OK);
    }


    @Hidden
    @PostMapping("/testRefund")
    public ResponseEntity testRefund(@RequestBody RefundRequest request) throws ApplicationException {

        String url = cashFreeRefundUrl;

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type", "application/json");
        Headers headers = builder.build();

        RefundResponse response = httpService.executePost(url, headers,
                request, new TypeReference<>() {
                });

        RefundDetails refundDetails = RefundDetails.builder()
                .subRefundId(response.getSubRefundId())
                .merchantRefundId(response.getMerchantRefundId())
                .paymentId(response.getPaymentId())
                .subReferenceId(response.getSubReferenceId())
                .refundAmount(response.getRefundAmount())
                .refundStatus(response.getRefundStatus())
                .build();

        log.info("Refund details : {} ", refundDetails);

        return ResponseEntity.ok("done");
    }

    @Hidden
    @PostMapping("/testCancelSubsciption/{subscriptionId}")
    public ResponseEntity testCancelSubsciption(@PathVariable("subscriptionId") String subscriptionId) throws ApplicationException {

        log.info("subscription id {} ", subscriptionId);

        String url = "";
        url = String.format("https://api.cashfree.com/api/v2/subscriptions/%s/cancel", subscriptionId);

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type", "application/json");
        builder.add("x-api-version", "2023-08-01");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        CancelSubscriptionResponse response = httpService.executePost(url, headers,
                null, new TypeReference<>() {
                });

        log.info("Cancel Subscription response details : {} ", response);

        return ResponseEntity.ok(response);
    }


    @Hidden
    @PostMapping("/rewardCalculate")
    public ResponseEntity calculateReward(@RequestBody RewardsRequest request) throws ApplicationException {

        List<RewardsResponse> rewardsResponses = new ArrayList<>();

        int onboardedUsers = 0;
        int totalFlats = request.getTotalFlats();
        BigDecimal totalBudget = request.getTotalBudget();
        BigDecimal usedBudget = BigDecimal.ZERO;

        while (onboardedUsers < totalFlats) {

            onboardedUsers++;

            Integer reward = calculateIncentive(totalBudget, usedBudget, onboardedUsers, totalFlats, request.getMinReward(), request.getMaxReward());



            usedBudget = usedBudget.add(new BigDecimal(reward));

            log.info("User : {} , reward : ₹{} , totalBudget : ₹{} , usedBudget : ₹ {} ", onboardedUsers, reward, totalBudget.intValue(), usedBudget.intValue());

            RewardsResponse response = RewardsResponse.builder()
                    .onboardedUser(onboardedUsers)
                    .reward(reward)
                    .totalBudget(totalBudget.intValue())
                    .usedBudget(usedBudget.intValue())
                    .build();

            rewardsResponses.add(response);

        }


        return ResponseEntity.ok(rewardsResponses);
    }

    public static Integer calculateIncentive(BigDecimal totalBudget, BigDecimal usedBudget, int onboardedUsers, int totalFlats, int minReward, int maxReward) {
        BigDecimal remainingBudget = totalBudget.subtract(usedBudget);
        if (remainingBudget.compareTo(BigDecimal.TEN) <= 0) {
            return BigDecimal.ZERO.intValue(); // Stop incentives if budget is nearly exhausted
        }

        // Calculate onboarding progress in percentage
        BigDecimal onboardingPercentage = BigDecimal.valueOf(onboardedUsers)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalFlats), 2, RoundingMode.HALF_UP);

        // Calculate probability weight dynamically
       // BigDecimal probabilityFactor = BigDecimal.ONE.subtract(onboardingPercentage.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));

        // Generate reward dynamically within min-max range, weighted by probability
        BigDecimal randomFactor = BigDecimal.valueOf(new Random().nextDouble()); // Random number between 0 and 1
//        BigDecimal reward = BigDecimal.valueOf(minReward)
//                .add(BigDecimal.valueOf(maxReward - minReward).multiply(probabilityFactor).multiply(randomFactor))
//                .setScale(0, RoundingMode.HALF_UP);


        BigDecimal reward = BigDecimal.valueOf(minReward)
                .add(BigDecimal.valueOf(maxReward - minReward).multiply(randomFactor))
                .setScale(0, RoundingMode.HALF_UP);


        // Ensure we don’t exceed budget
//        BigDecimal maxPossibleReward = remainingBudget.divide(BigDecimal.valueOf(totalFlats - onboardedUsers + 1), RoundingMode.HALF_UP);

        BigDecimal maxPossibleReward = remainingBudget.multiply(BigDecimal.valueOf(0.1)); // Max 10% of remaining budget


        return reward.min(maxPossibleReward).intValue();
    }


    @Hidden
    @GetMapping("/download-receipt")
    public ResponseEntity<byte[]> downloadReceipt() {
        try {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=receipt.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(societyServicel.generateInvoicePdf(487L));
        } catch (DocumentException e) {
            throw new RuntimeException(e);
        }

    }

    @Hidden
    @GetMapping("/test-error-notification")
    public ResponseEntity<String> testErrorNotification() {
        log.info("Testing error notification email template");

        try {
            // Simulate a NullPointerException
            String testString = null;
            testString.length(); // This will throw NullPointerException
        } catch (Exception e) {
            // Send error notification using the simplified method
                emailService.sendErrorNotification(
                        "ops@example.com",
                        "Test Error Notification",
                        e,
                        "production-server-1",
                        "Production",
                        "PingController"
                );
                log.info("Error notification email sent successfully");
                return ResponseEntity.ok("Error notification email sent successfully");
        }
        return ResponseEntity.ok("Test completed");
    }


    }
