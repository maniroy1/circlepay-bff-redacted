package com.tapup.user_bff.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tapup.user_bff.app_enum.*;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.decentro.response.DecentroPresentationResponse;
import com.tapup.user_bff.dto.decentro.response.DecentroPresentationStatusResponse;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.repository.*;
import com.tapup.user_bff.service.AuthService;
import com.tapup.user_bff.service.LoansStagesService;
import com.tapup.user_bff.service.RepaymentScheduleService;
import com.tapup.user_bff.service.SmsService;
import com.tapup.user_bff.service.FirebaseNotificationService;
import com.tapup.user_bff.service.SubscriptionDetailsService;
import com.tapup.user_bff.service.UserBonusService;
import com.tapup.user_bff.utils.DateUtils;
import com.tapup.user_bff.utils.DiscountUtils;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
@Slf4j
@ConditionalOnProperty(name = "scheduler.check-presentation-status.enabled", havingValue = "true", matchIfMissing = false)
public class CheckPresentationStatusScheduler {

    private RepaymentScheduleRepository repaymentScheduleRepository;
    private RepaymentAttemptsRepository repaymentAttemptsRepository;
    private LoansRepository loansRepository;
    private LineOfCreditRepository lineOfCreditRepository;
    private final HttpService httpService;
    private AuthService authService;
    private DateUtils dateUtils;
    private final RepaymentScheduleService repaymentScheduleService;
    private final InstallmentDiscountRepository installmentDiscountRepository;
    private final DiscountUtils discountUtils;
    private final UserRepository userRepository;
    private final DecentroTrackerRepository decentroTrackerRepository;
    private final LoansStagesService loansStagesService;
    private final UserBonusService userBonusService;
    private final SubscriptionDetailsService subscriptionDetailsService;
    private final SmsService smsService;
    private final FirebaseNotificationService firebaseNotificationService;
    private final EmailService emailService;

    @Value("${decentro.presentation.status}")
    private String decentroPresentationStatusUrl;

    @Value("${decentro.request.id}")
    private String decentroRequestId;

    @Value("${decentro.request.secret.key}")
    private String decentroRequestSecretKey;


    @Autowired
    public CheckPresentationStatusScheduler(HttpService httpService, RepaymentScheduleService repaymentScheduleService,
                                         InstallmentDiscountRepository installmentDiscountRepository, DiscountUtils discountUtils,
                                         DateUtils dateUtils, AuthService authService, LineOfCreditRepository lineOfCreditRepository,
                                         LoansRepository loansRepository, RepaymentAttemptsRepository repaymentAttemptsRepository,
                                         RepaymentScheduleRepository repaymentScheduleRepository, UserRepository userRepository,
                                         DecentroTrackerRepository decentroTrackerRepository, LoansStagesService loansStagesService,
                                         UserBonusService userBonusService, SubscriptionDetailsService subscriptionDetailsService,
                                         SmsService smsService, FirebaseNotificationService firebaseNotificationService,
                                         EmailService emailService) {
        this.httpService = httpService;
        this.repaymentScheduleService = repaymentScheduleService;
        this.installmentDiscountRepository = installmentDiscountRepository;
        this.discountUtils = discountUtils;
        this.dateUtils = dateUtils;
        this.authService = authService;
        this.lineOfCreditRepository = lineOfCreditRepository;
        this.loansRepository = loansRepository;
        this.repaymentAttemptsRepository = repaymentAttemptsRepository;
        this.repaymentScheduleRepository = repaymentScheduleRepository;
        this.userRepository = userRepository;
        this.decentroTrackerRepository = decentroTrackerRepository;
        this.loansStagesService = loansStagesService;
        this.userBonusService = userBonusService;
        this.subscriptionDetailsService = subscriptionDetailsService;
        this.smsService = smsService;
        this.firebaseNotificationService = firebaseNotificationService;
        this.emailService = emailService;
    }


    // Every 1 hour
    // @Scheduled(cron = "0 0 * * * *", zone = "Asia/Kolkata")
    
    // Every 1 minute (for testing)
    @Scheduled(cron = "0 * * * * *", zone = "Asia/Kolkata")
    public void checkPresentationStatus() throws InterruptedException, ApplicationException {

        log.info("Check Presentation Status Scheduler started....");

        LocalDate today = LocalDate.now();
        // Fetch 100 RepaymentAttempts with PRESENTED status, ordered by latest updatedAt in DESC order
        int pageNumber = 0;
        int pageSize = 100;

        Sort sort = Sort.by(Sort.Order.desc("updatedAt"));
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        Page<RepaymentAttempts> repaymentAttemptsPage = repaymentAttemptsRepository.findByStatus(RepaymentAttemptStatus.PRESENTED.name(), pageable);

        log.info("Found {} RepaymentAttempts with PRESENTED status", repaymentAttemptsPage.getContent().size());

        if (!CollectionUtils.isEmpty(repaymentAttemptsPage.getContent())) {
            for (RepaymentAttempts repaymentAttempts : repaymentAttemptsPage.getContent()) {
                log.info("Processing RepaymentAttempt ID: {}", repaymentAttempts.getId());
                
                try {
                    // Check if decentroPresentationId is available
                    if (repaymentAttempts.getDecentroPresentationId() == null || repaymentAttempts.getDecentroPresentationId().isEmpty()) {
                        log.warn("RepaymentAttempt ID: {} has no decentroPresentationId, skipping", repaymentAttempts.getId());
                        continue;
                    }
                    
                    // Build the API URL with presentation_sequence_id parameter
                    String apiUrl = decentroPresentationStatusUrl + "?presentation_sequence_id=" + repaymentAttempts.getDecentroPresentationId();
                    
                    // Set headers
                    HttpHeaders headers = new HttpHeaders();
                    headers.setAccept(java.util.Collections.singletonList(MediaType.APPLICATION_JSON));
                    headers.set("client_id", decentroRequestId);
                    headers.set("client_secret", decentroRequestSecretKey);
                    
                    // Create HTTP entity
                    HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                    
                    // Make the GET request
                    RestTemplate restTemplate = new RestTemplate();
                    ResponseEntity<DecentroPresentationStatusResponse> response;

                    try {
                        response = restTemplate.exchange(apiUrl, HttpMethod.GET, requestEntity, DecentroPresentationStatusResponse.class);
                    } catch (HttpClientErrorException e) {
                        log.error("Third-party API Error - URL: {}, Status: {}, Response Body: {}", apiUrl, e.getStatusCode(), e.getResponseBodyAsString());
                        emailService.sendErrorNotification(
                            "ops@example.com",
                            "Third-party API Error",
                            e,
                            "production-server-1",
                            "Production",
                            "CheckPresentationStatusScheduler"
                        );

                        // Try parsing the error response
                        ObjectMapper objectMapper = new ObjectMapper();
                        DecentroPresentationStatusResponse errorResponse = null;
                        try {
                            errorResponse = objectMapper.readValue(e.getResponseBodyAsString(), DecentroPresentationStatusResponse.class);
                        } catch (JsonProcessingException jsonEx) {
                            log.error("Failed to parse error response for RepaymentAttempt ID: {}", repaymentAttempts.getId(), jsonEx);
                        }

                        response = new ResponseEntity<>(errorResponse, e.getStatusCode());
                    } catch (HttpServerErrorException e) {
                        log.error("Third-party Server Error - URL: {}, Status: {}, Response Body: {}", apiUrl, e.getStatusCode(), e.getResponseBodyAsString());
                        emailService.sendErrorNotification(
                            "ops@example.com",
                            "Third-party Server Error in decentro presentation status check",
                            e,
                            "production-server-1",
                            "Production",
                            "CheckPresentationStatusScheduler"
                        );
                        continue;
                    }
                    
                    // Process response
                    log.info("Response Code for RepaymentAttempt ID: {} - {}", repaymentAttempts.getId(), response.getStatusCode().value());
                    log.info("Response Body for RepaymentAttempt ID: {} - {}", repaymentAttempts.getId(), response.getBody());
                    
                    // Save tracking information (outside status condition)
                    if (response.getBody() != null) {
                        ObjectMapper objectMapper = new ObjectMapper();
                        String trackerResponse;
                        try {
                            trackerResponse = objectMapper.writeValueAsString(response.getBody());
                        } catch (Exception e) {
                            log.error("Error converting response to JSON for RepaymentAttempt ID: {}", repaymentAttempts.getId(), e);
                            continue;
                        }
                        
                        DecentroTracker responseTracker = DecentroTracker.builder()
                                .referenceId(repaymentAttempts.getDecentroReferenceId())
                                .loanId(repaymentAttempts.getLoanId())
                                .repaymentScheduleId(repaymentAttempts.getRepaymentScheduleId())
                                .decentroTransactionId(response.getBody().getDecentroTxnId())
                                .decentroAction(DecentroActionEnum.PRESENTATION_STATUS_CHECK.name())
                                .data(trackerResponse)
                                .build();
                        decentroTrackerRepository.save(responseTracker);
                        
                        log.info("Saved tracking info for RepaymentAttempt ID: {}", repaymentAttempts.getId());
                    }
                    
                    // Process successful response and update RepaymentAttempt status
                    if (response.getStatusCode().value() == 200 && 
                        response.getBody() != null && 
                        "SUCCESS".equals(response.getBody().getApiStatus()) &&
                        response.getBody().getData() != null &&
                        response.getBody().getData().getPresentationDetail() != null) {
                        
                        String presentationStatus = response.getBody().getData().getPresentationDetail().getStatus();
                        log.info("Presentation detail status for RepaymentAttempt ID: {} is {}", repaymentAttempts.getId(), presentationStatus);

                        log.info("Fetching RepaymentSchedule ID: {} to update status to PAID", repaymentAttempts.getRepaymentScheduleId());
                        Optional<RepaymentSchedule> optionalRepaymentSchedule = repaymentScheduleRepository.findById(repaymentAttempts.getRepaymentScheduleId());
                        RepaymentSchedule repaymentSchedule = optionalRepaymentSchedule.get();

                        if ("SUCCESS".equals(presentationStatus)) {
                            log.info("Updating RepaymentAttempt ID: {} status to SUCCESS", repaymentAttempts.getId());
                            repaymentAttempts.setStatus(RepaymentAttemptStatus.SUCCESS.name());
                            repaymentAttemptsRepository.save(repaymentAttempts);
                            
                            // Fetch RepaymentSchedule and update status to PAID


                                repaymentSchedule.setStatus(RepaymentStatus.PAID.name());
                                repaymentSchedule.setRepaymentAmountPaid(repaymentSchedule.getRepaymentAmountExpected());
                                repaymentSchedule.setRepaymentDatePaid(today);

                                repaymentScheduleRepository.save(repaymentSchedule);
                                log.info("RepaymentSchedule ID: {} status updated to PAID", repaymentSchedule.getId());
                                
                                // Check if all RepaymentSchedules for this loan are PAID
                                Long loanId = repaymentSchedule.getLoanId();
                                log.info("Checking if all RepaymentSchedules for loan ID: {} are PAID", loanId);
                                
                                List<RepaymentSchedule> allSchedulesForLoan = repaymentScheduleRepository.findByLoanId(loanId);
                                boolean allSchedulesPaid = allSchedulesForLoan.stream()
                                        .allMatch(schedule -> RepaymentStatus.PAID.name().equals(schedule.getStatus()));
                                
                                if (allSchedulesPaid) {
                                    log.info("All RepaymentSchedules for loan ID: {} are PAID. Updating loan status to PAID", loanId);
                                    Optional<Loans> optionalLoan = loansRepository.findById(loanId);
                                    
                                    if (optionalLoan.isPresent()) {
                                        Loans loan = optionalLoan.get();
                                        loan.setStatus(LoanStatus.PAID.name());
                                        loan.setFinalPaymentDate(today);
                                        loansRepository.save(loan);
                                        loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

                                        // update USER BONUS to set the status as ACTIVE
                                        userBonusService.updateUserBonusStatusByLoanId(loan.getId(), BonusStatus.ACTIVE);

                                        log.info("Loan ID: {} status updated to PAID", loan.getId());

                                        // Send SMS notifications for payment completion
                                        try {
                                            // Fetch lender and borrower information
                                            Optional<User> optionalLender = userRepository.findById(loan.getLenderId());
                                            Optional<User> optionalBorrower = userRepository.findById(loan.getBorrowerId());
                                            
                                            if (optionalLender.isPresent() && optionalBorrower.isPresent()) {
                                                User lender = optionalLender.get();
                                                User borrower = optionalBorrower.get();
                                                
                                                String borrowerName = borrower.getFirstName();
                                                if (StringUtils.isNotEmpty(borrower.getLastName())) {
                                                    borrowerName = borrowerName + " " + borrower.getLastName();
                                                }
                                                
                                                // Send SMS to supplier (lender) - payment received notification
                                                if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                                                    boolean supplierSmsResult = smsService.paymentPaidSupplierSms(
                                                        lender.getPhoneNumber(),
                                                        repaymentSchedule.getRepaymentAmountPaid(),
                                                        borrowerName
                                                    );
                                                    log.info("Payment paid supplier SMS sent to lender {}: {}", 
                                                        lender.getPhoneNumber(), supplierSmsResult ? "SUCCESS" : "FAILED");
                                                    
                                                    // Send Firebase notification to lender
                                                    try {
                                                        Map<String, String> params = new HashMap<>();
                                                        params.put("transactionId", loan.getId().toString());
                                                        
                                                        firebaseNotificationService.sendFcm(
                                                            lender.getId(),
                                                            "Payment received",
                                                            "₹" + repaymentSchedule.getRepaymentAmountPaid() + " received from " + borrowerName + ".",
                                                            "TransactionLog",
                                                            params
                                                        );
                                                        log.info("Firebase notification sent to lender {}", lender.getId());
                                                    } catch (Exception fcmEx) {
                                                        log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                                                    }
                                                }

                                                // Send SMS to merchant (borrower) - payment confirmation notification  
                                                if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                                                    String lenderBusinessName = StringUtils.isNotEmpty(lender.getBusinessName()) 
                                                        ? lender.getBusinessName() : lender.getFirstName();
                                                    String appUrl = "https://circlepay.in/";
                                                    
                                                    boolean merchantSmsResult = smsService.paymentPaidMerchantSms(
                                                        borrower.getPhoneNumber(),
                                                        repaymentSchedule.getRepaymentAmountPaid(),
                                                        lenderBusinessName,
                                                        null
                                                    );
                                                    log.info("Payment paid merchant SMS sent to borrower {}: {}", 
                                                        borrower.getPhoneNumber(), merchantSmsResult ? "SUCCESS" : "FAILED");
                                                    
                                                    // Send Firebase notification to borrower
                                                    try {
                                                        Map<String, String> params = new HashMap<>();
                                                        params.put("transactionId", loan.getId().toString());
                                                        
                                                        firebaseNotificationService.sendFcm(
                                                            borrower.getId(),
                                                            "Payment successful",
                                                            "₹" + repaymentSchedule.getRepaymentAmountPaid() + " paid to " + lenderBusinessName + ".",
                                                            "TransactionLog",
                                                            params
                                                        );
                                                        log.info("Firebase notification sent to borrower {}", borrower.getId());
                                                    } catch (Exception fcmEx) {
                                                        log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
                                                    }
                                                }
                                            } else {
                                                log.warn("Could not fetch lender or borrower information for loan: {}", loan.getId());
                                            }
                                        } catch (Exception smsEx) {
                                            log.error("Error sending payment notification SMS for loan: {}", loan.getId(), smsEx);
                                        }

                                        try {
                                            if(loan.getPartner().name().equals(PartnerEnum.CASHFREE.name()))
                                                subscriptionDetailsService.cancelCashFreeSubscription(loan.getSubscriptionId());
                                            if(loan.getPartner().name().equals(PartnerEnum.DECENTRO.name()))
                                                subscriptionDetailsService.cancelDecentroSubscription(loan.getDecentroMandateId(), loanId);
                                        } catch (ApplicationException ex) {
                                            log.error("Error occurred during cancellation of subscription ", ex);
                                        }

                                    } else {
                                        log.warn("Loan ID: {} not found", loanId);
                                    }

                                } else {
                                    log.info("Not all RepaymentSchedules for loan ID: {} are PAID yet", loanId);
                                }

                        } else if ("FAILED".equals(presentationStatus)) {
                            log.info("Updating RepaymentAttempt ID: {} status to FAILED", repaymentAttempts.getId());

                            String paymentMessage = StringUtils.isNotEmpty(response.getBody().getData().getPresentationDetail().getStatusDescription())
                                    ? response.getBody().getData().getPresentationDetail().getStatusDescription() : "";

                            Loans loans = loansRepository.findById(repaymentSchedule.getLoanId()).get();

                            if(loans.getStatus().equals(LoanStatus.PAID.name())
                                    || loans.getStatus().equals(LoanStatus.SETTLED.name())
                                    || loans.getStatus().equals(LoanStatus.CANCELLED.name())) {

                                if(repaymentAttempts != null) {
                                    repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                                    repaymentAttempts.setDescription("Transaction is been marked " + loans.getStatus() + " by merchant");
                                    repaymentAttemptsRepository.save(repaymentAttempts);
                                }
                                log.info("Skipping failed repayment as loan status is {} : ", loans.getStatus());
                            }

                            LocalDate paymentDate = repaymentSchedule.getUpdatedDateExpected();
                            int counter = 1;
                            LocalDate nextPaymentDate = null;
                            while(true) {
                                nextPaymentDate = paymentDate.plusDays(counter);
                                Pageable pageable1 = PageRequest.of(0, 1);
                                Page<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.findByDateAndLoanId(nextPaymentDate, loans.getId(), pageable1);
                                if(CollectionUtils.isEmpty(repaymentSchedules.getContent())) {
                                    break;
                                }
                                counter++;
                            }

                            if(loans.getStatus().equals(LoanStatus.PAUSED.name())) {

                                if(repaymentAttempts != null) {
                                    repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                                    repaymentAttempts.setDescription("Transaction is been marked " + loans.getStatus() + " by merchant");
                                    repaymentAttemptsRepository.save(repaymentAttempts);
                                }

                                repaymentSchedule.setUpdatedDateExpected(nextPaymentDate);
                                repaymentSchedule.setStatus(RepaymentStatus.FAILED.name());
                                repaymentSchedule.setRemarks("Payment request was declined from user mandate");
                                repaymentScheduleService.saveRepaymentScheduleObj(repaymentSchedule);
                            }

                            log.info("processPaymentNotification CHARGE Status received FAILED ");
                            repaymentSchedule.setStatus(RepaymentStatus.FAILED.name());

                            if(StringUtils.isNotEmpty(paymentMessage)) {
                                if(paymentMessage.contains("INSUFFICIENT FUNDS")) {
                                    repaymentSchedule.setRemarks("Insufficient funds in user bank account.");
                                }
                            }

                            repaymentSchedule.setUpdatedDateExpected(nextPaymentDate);
                            //schedule.setRetryCount(schedule.getRetryCount() + 1);

                            repaymentScheduleService.saveRepaymentScheduleObj(repaymentSchedule);

                            if(repaymentAttempts != null) {
                                repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                                repaymentAttemptsRepository.save(repaymentAttempts);
                            }

                            loans.setStatus(LoanStatus.FAILED.name());
                            loansRepository.save(loans);
                            loansStagesService.createLoanStage(loans.getId(), loans.getStatus());

                        } else if ("PENDING".equals(presentationStatus)) {
                            log.info("RepaymentAttempt ID: {} status is PENDING, no action taken", repaymentAttempts.getId());
                            // Don't do anything for PENDING status
                        } else {
                            log.warn("Unknown presentation status '{}' for RepaymentAttempt ID: {}", presentationStatus, repaymentAttempts.getId());
                        }
                    } else {
                        log.info("Conditions not met for status update for RepaymentAttempt ID: {}", repaymentAttempts.getId());
                    }
                    
                } catch (Exception ex) {
                    log.error("Exception occurred while processing RepaymentAttempt ID: {}", repaymentAttempts.getId(), ex);
                }
            }
        } else {
            log.info("No RepaymentAttempts found with PRESENTED status");
        }

        log.info("Check Presentation Status Scheduler completed");

    }



}