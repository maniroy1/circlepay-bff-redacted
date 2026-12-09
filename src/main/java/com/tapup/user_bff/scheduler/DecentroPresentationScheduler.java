package com.tapup.user_bff.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tapup.user_bff.app_enum.*;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.decentro.response.DecentroPresentationResponse;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.repository.*;
import com.tapup.user_bff.service.AuthService;
import com.tapup.user_bff.service.LoansStagesService;
import com.tapup.user_bff.service.RepaymentScheduleService;
import com.tapup.user_bff.utils.DateUtils;
import com.tapup.user_bff.utils.DiscountUtils;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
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
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
@Slf4j
@ConditionalOnProperty(name = "scheduler.decentro-presentation.enabled", havingValue = "true", matchIfMissing = false)
public class DecentroPresentationScheduler {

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
    private final EmailService emailService;

    @Value("${decentro.debit.presentation}")
    private String decentroDebitPresentationUrl;

    @Value("${decentro.request.id}")
    private String decentroRequestId;

    @Value("${decentro.request.secret.key}")
    private String decentroRequestSecretKey;


    @Autowired
    public DecentroPresentationScheduler(HttpService httpService, RepaymentScheduleService repaymentScheduleService,
                                         InstallmentDiscountRepository installmentDiscountRepository, DiscountUtils discountUtils,
                                         DateUtils dateUtils, AuthService authService, LineOfCreditRepository lineOfCreditRepository,
                                         LoansRepository loansRepository, RepaymentAttemptsRepository repaymentAttemptsRepository,
                                         RepaymentScheduleRepository repaymentScheduleRepository, UserRepository userRepository,
                                         DecentroTrackerRepository decentroTrackerRepository, LoansStagesService loansStagesService,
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
        this.emailService = emailService;
    }


    // Every 2 minutes starting from 1 AM till 23 PM
    @Scheduled(cron = "0 0/2 9-23 * * *", zone = "Asia/Kolkata")
    public void execute() throws InterruptedException, ApplicationException {

        log.info("Decentro Payment Debit Presentation Scheduler started....");
        DateTimeFormatter CUSTOM_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        LocalDate tomorrow = today.plusDays(1L);

        String tomorrowDateStr = tomorrow.format(CUSTOM_FORMATTER);

        log.info("Decentro Payment Pre Debit Scheduler operating date : {} ", tomorrowDateStr);
        int pageNumber = 0;
        int pageSize = 100;

        Sort sort = Sort.by(Sort.Order.asc("createdAt"));
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        Page<RepaymentAttempts> repaymentAttemptsPage = repaymentAttemptsRepository.findByStatusAndScheduledOnAndPartner(today, now, RepaymentStatus.INITIATED.name(), PartnerEnum.DECENTRO.name(), pageable);

        log.info("Decentro Payment Debit presentation repayments Size : {} ", repaymentAttemptsPage.getContent().size());

        if (!CollectionUtils.isEmpty(repaymentAttemptsPage.getContent())) {

            for (RepaymentAttempts repaymentAttempts : repaymentAttemptsPage.getContent()) {
                log.info("processing payment debit presentation for repayment attempt id : {} , repayment schedule id : {} ", repaymentAttempts.getId(), repaymentAttempts.getRepaymentScheduleId());

                try {

                    Optional<Loans> optionalLoans = loansRepository.findById(repaymentAttempts.getLoanId());
                    if (optionalLoans.isEmpty())
                        throw new ApplicationException("Loan details not found for id : {} " + repaymentAttempts.getLoanId());
                    Loans loans = optionalLoans.get();

                    Optional<User> optionalBorrower = userRepository.findById(loans.getBorrowerId());
                    if (optionalBorrower.isEmpty())
                        throw new ApplicationException("Borrower details not found for id : {} " + repaymentAttempts.getLoanId());
                    User borrower = optionalBorrower.get();

                    Optional<User> optionalLender = userRepository.findById(loans.getLenderId());
                    if (optionalLender.isEmpty())
                        throw new ApplicationException("Lender details not found for id : {} " + repaymentAttempts.getLoanId());
                    User lender = optionalBorrower.get();

                    String referenceId = UUID.randomUUID().toString();

                    Map<String, Object> requestBody = new HashMap<>();
                    requestBody.put("reference_id", referenceId);
                    requestBody.put("presentation_sequence_id", repaymentAttempts.getDecentroPresentationId());
                    requestBody.put("purpose_message", "Payment From " + borrower.getFirstName() + " to " + lender.getFirstName());

                    // Convert request body to JSON
                    ObjectMapper objectMapper = new ObjectMapper();
                    objectMapper.registerModule(new JavaTimeModule());
                    String jsonRequest;
                    try {
                        jsonRequest = objectMapper.writeValueAsString(requestBody);
                    } catch (Exception e) {
                        throw new ApplicationException("Error converting request to JSON" + requestBody);
                    }

                    DecentroTracker requestTracker = DecentroTracker.builder()
                            .referenceId(repaymentAttempts.getDecentroReferenceId())
                            .loanId(loans.getId())
                            .repaymentScheduleId(repaymentAttempts.getRepaymentScheduleId())
                            .decentroAction(DecentroActionEnum.PRESENTATION_REQUEST.name())
                            .data(jsonRequest)
                            .build();
                    decentroTrackerRepository.save(requestTracker);

                    // Set headers
                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    headers.setAccept(java.util.Collections.singletonList(MediaType.APPLICATION_JSON));
                    headers.set("client_id", decentroRequestId);
                    headers.set("client_secret", decentroRequestSecretKey);

                    // Create HTTP entity
                    HttpEntity<String> requestEntity = new HttpEntity<>(jsonRequest, headers);

                    // Make the request
                    RestTemplate restTemplate = new RestTemplate();
                    ResponseEntity<DecentroPresentationResponse> response;

                    try {
                        response = restTemplate.exchange(decentroDebitPresentationUrl, HttpMethod.POST, requestEntity, DecentroPresentationResponse.class);
                    } catch (HttpClientErrorException e) {
                        log.error("Third-party API Error - URL: {}, Status: {}, Response Body: {}", decentroDebitPresentationUrl, e.getStatusCode(), e.getResponseBodyAsString());
                        emailService.sendErrorNotification(
                            "ops@example.com",
                            "Third-party API Error",
                            e,
                            "production-server-1",
                            "Production",
                            "DecentroPresentationScheduler"
                        );

                        // Try parsing the error response to DecentroPresentationResponse
                        ObjectMapper objectMapper1 = new ObjectMapper();
                        DecentroPresentationResponse errorResponse = null;
                        try {
                            errorResponse = objectMapper1.readValue(e.getResponseBodyAsString(), DecentroPresentationResponse.class);
                        } catch (JsonProcessingException jsonEx) {
                            log.error("Failed to parse error response", jsonEx);
                        }

                        // Return a ResponseEntity with the parsed error response or a default error object
                        response = new ResponseEntity<>(errorResponse, e.getStatusCode());
                    } catch (HttpServerErrorException e) {
                        log.error("Third-party Server Error - URL: {}, Status: {}, Response Body: {}", decentroDebitPresentationUrl, e.getStatusCode(), e.getResponseBodyAsString());
                        emailService.sendErrorNotification(
                            "ops@example.com",
                            "Third-party Server Error in decentro presentation",
                            e,
                            "production-server-1",
                            "Production",
                            "DecentroPresentationScheduler"
                        );
                        continue;
                    }

                    // Print response
                    log.info("Response Code: {} ", response.getStatusCode().value());
                    log.info("Response Body: {}", response.getBody());

                    if (response.getStatusCode().value() == 200 && response.getBody() != null) {
                        repaymentAttempts.setStatus(RepaymentAttemptStatus.PRESENTED.name());
                        repaymentAttempts.setDecentroReferenceId(referenceId);
                        repaymentAttemptsRepository.save(repaymentAttempts);

                        String trackerResponse;
                        try {
                            trackerResponse = objectMapper.writeValueAsString(response.getBody());
                        } catch (Exception e) {
                            throw new RuntimeException("Error converting request to JSON", e);
                        }
                        DecentroTracker responseTracker = DecentroTracker.builder()
                                .referenceId(repaymentAttempts.getDecentroReferenceId())
                                .loanId(loans.getId())
                                .repaymentScheduleId(repaymentAttempts.getRepaymentScheduleId())
                                .decentroTransactionId(response.getBody().getDecentroTxnId())
                                .decentroAction(DecentroActionEnum.PRESENTATION_RESPONSE.name())
                                .data(trackerResponse)
                                .build();
                        decentroTrackerRepository.save(responseTracker);

                    } else {
                        repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                        repaymentAttempts.setDecentroReferenceId(referenceId);
                        repaymentAttemptsRepository.save(repaymentAttempts);
                        RepaymentSchedule repaymentSchedule = repaymentScheduleService.findById(repaymentAttempts.getRepaymentScheduleId()).get();

                        if(response.getBody().getResponseKey().equals("error_upi_autopay_mandate_not_active") ||
                        response.getBody().getResponseKey().equals("error_mandate_not_active")) {
                            repaymentSchedule.setStatus(RepaymentStatus.CANCELLED.name());
                            loans.setStatus(LoanStatus.CANCELLED.name());
                            loansRepository.save(loans);
                            loansStagesService.createLoanStage(loans.getId(), loans.getStatus());
                        }

                        else {
                            repaymentSchedule.setStatus(RepaymentStatus.FAILED.name());

                            // Logic to set next available date for failed repayment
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
                            repaymentScheduleService.saveRepaymentScheduleObj(repaymentSchedule);
                        }

                        String trackerResponse;
                        try {
                            trackerResponse = objectMapper.writeValueAsString(response.getBody());
                        } catch (Exception e) {
                            throw new RuntimeException("Error converting request to JSON", e);
                        }
                        DecentroTracker responseTracker = DecentroTracker.builder()
                                .referenceId(repaymentAttempts.getDecentroReferenceId())
                                .loanId(loans.getId())
                                .repaymentScheduleId(repaymentAttempts.getRepaymentScheduleId())
                                .decentroTransactionId(response.getBody().getDecentroTxnId())
                                .decentroAction(DecentroActionEnum.PRESENTATION_RESPONSE.name())
                                .data(trackerResponse)
                                .build();
                        decentroTrackerRepository.save(responseTracker);
                    }

                } catch (ApplicationException ex) {
                    log.error("Exception occurred in payment scheduler :", ex);
                }
            }

        }


    }



}
