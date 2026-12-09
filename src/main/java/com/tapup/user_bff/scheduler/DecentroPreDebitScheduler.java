package com.tapup.user_bff.scheduler;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tapup.user_bff.app_enum.*;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.constants.ApplicationConstant;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CreatePaymentNewRequest;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CreatePaymentNewResponse;
import com.tapup.user_bff.dto.decentro.response.DecentroPreDebitNotificationResponse;
import com.tapup.user_bff.dto.decentro.response.DecentroPresentationResponse;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.repository.*;
import com.tapup.user_bff.service.AuthService;
import com.tapup.user_bff.service.RepaymentScheduleService;
import com.tapup.user_bff.service.SmsService;
import com.tapup.user_bff.service.FirebaseNotificationService;
import com.tapup.user_bff.utils.DateUtils;
import com.tapup.user_bff.utils.DiscountUtils;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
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
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.tapup.user_bff.constants.ApplicationConstant.*;

@Component
@Slf4j
@ConditionalOnProperty(name = "scheduler.decentro-pre-debit.enabled", havingValue = "true", matchIfMissing = false)
public class DecentroPreDebitScheduler {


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
    private final DecentroTrackerRepository decentroTrackerRepository;
    private final UserRepository userRepository;
    private final SmsService smsService;
    private final FirebaseNotificationService firebaseNotificationService;
    private final EmailService emailService;

    @Value("${decentro.debit.notification}")
    private String decentroDebitNotificationUrl;

    @Value("${decentro.request.id}")
    private String decentroRequestId;

    @Value("${decentro.request.secret.key}")
    private String decentroRequestSecretKey;


    @Autowired
    public DecentroPreDebitScheduler(HttpService httpService, RepaymentScheduleService repaymentScheduleService,
                                     InstallmentDiscountRepository installmentDiscountRepository, DiscountUtils discountUtils,
                                     DateUtils dateUtils, AuthService authService, LineOfCreditRepository lineOfCreditRepository,
                                     LoansRepository loansRepository, RepaymentAttemptsRepository repaymentAttemptsRepository,
                                     RepaymentScheduleRepository repaymentScheduleRepository, DecentroTrackerRepository decentroTrackerRepository,
                                     UserRepository userRepository, SmsService smsService, FirebaseNotificationService firebaseNotificationService,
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
        this.decentroTrackerRepository =  decentroTrackerRepository;
        this.userRepository = userRepository;
        this.smsService = smsService;
        this.firebaseNotificationService = firebaseNotificationService;
        this.emailService = emailService;
    }

    // Runs every 2 minutes starting from 6 AM to 11:58 PM IST
    @Scheduled(cron = "0 0/2 9-23 * * *", zone = "Asia/Kolkata")
    public void execute() throws InterruptedException, ApplicationException {

        log.info("Decentro Payment Pre Debit Scheduler started....");
        DateTimeFormatter CUSTOM_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        LocalDate today = LocalDate.now();

        LocalDate tomorrow = today.plusDays(1L);

        String tomorrowDateStr = tomorrow.format(CUSTOM_FORMATTER);

        log.info("Decentro Payment Pre Debit Scheduler operating date : {} ", tomorrowDateStr);
        int pageNumber = 0;
        int pageSize = 50;

        List<String> status = new ArrayList<>();
        status.add(RepaymentStatus.ACTIVE.name());
        status.add(RepaymentStatus.FAILED.name());
        status.add(RepaymentStatus.PAUSED.name());

        Sort sort = Sort.by(Sort.Order.asc("updatedAt"));
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        Page<RepaymentSchedule> repaymentSchedules = repaymentScheduleRepository.findByDateAndStatusesAndPartnerWithRetryLimit(tomorrow, status, PartnerEnum.DECENTRO.name(), 2, pageable);

        log.info("Decentro Payment Pre Debit Scheduler Repayment Schedule Size : {} ", repaymentSchedules.getContent().size());

        if(!CollectionUtils.isEmpty(repaymentSchedules.getContent())) {

            for (RepaymentSchedule repaymentSchedule : repaymentSchedules.getContent()) {

                try {

                    Optional<Loans> optionalLoans = loansRepository.findById(repaymentSchedule.getLoanId());
                    if(optionalLoans.isEmpty())
                        throw new ApplicationException("Loan details not found for id : {} " + repaymentSchedule.getLoanId());
                    Loans loans = optionalLoans.get();

                    // Check if repayment schedule was created today and within 10 minutes from current time
                    if (repaymentSchedule.getCreatedAt() != null) {
                        LocalDate scheduleCreatedDate = repaymentSchedule.getCreatedAt().toInstant()
                            .atZone(ZoneId.systemDefault()).toLocalDate();
                        
                        // Only apply 10-minute rule to repayment schedules created today (first payment)
                        if (scheduleCreatedDate.equals(today)) {
                            long currentTime = System.currentTimeMillis();
                            long timeDifferenceMinutes = (currentTime - repaymentSchedule.getCreatedAt().getTime()) / (1000 * 60);
                            if (timeDifferenceMinutes < 10) {
                                log.info("Skipping repayment schedule ID: {} for loan ID: {} - first payment schedule created within 10 minutes (time difference: {} minutes)", 
                                        repaymentSchedule.getId(), loans.getId(), timeDifferenceMinutes);
                                continue;
                            }
                        }
                    }

                    Optional<LineOfCredit> optionalLineOfCredit = lineOfCreditRepository.findById(loans.getLocId());
                    if(optionalLineOfCredit.isEmpty())
                        throw new ApplicationException("Line of Credit details not found for id : {} " + repaymentSchedule.getLoanId());
                    LineOfCredit lineOfCredit = optionalLineOfCredit.get();

                    if(repaymentSchedule.getStatus().equals(RepaymentStatus.ACTIVE.name()) ||
                            repaymentSchedule.getStatus().equals(RepaymentStatus.FAILED.name())) {

                        log.info("Decentro Payment Pre Debit Scheduler loan ID : {}, repayment schedule ID : {}, amount : {}, Repayment Date : {} ", loans.getId(),
                                repaymentSchedule.getId(), repaymentSchedule.getRepaymentAmountExpected(), repaymentSchedule.getUpdatedDateExpected());

                       processDecentroPreDebitFlow(loans, lineOfCredit, repaymentSchedule);

                    } else if(repaymentSchedule.getStatus().equals(RepaymentStatus.PAUSED.name())) {

                        int counter = 1;
                        LocalDate nextPaymentDate1 = null;
                        LocalDate paymentDate1 = repaymentSchedule.getUpdatedDateExpected();
                        while(true) {
                            nextPaymentDate1 = paymentDate1.plusDays(counter);
                            Pageable pageable1 = PageRequest.of(0, 1);
                            Page<RepaymentSchedule> repaymentSchedules1 = repaymentScheduleService.findByDateAndLoanId(nextPaymentDate1, loans.getId(), pageable1);
                            if(CollectionUtils.isEmpty(repaymentSchedules1.getContent())) {
                                break;
                            }
                            counter++;
                        }

                        repaymentSchedule.setUpdatedDateExpected(nextPaymentDate1);
                        repaymentSchedule = repaymentScheduleRepository.save(repaymentSchedule);

                        RepaymentAttempts attempts = RepaymentAttempts.builder()
                                .loanId(repaymentSchedule.getLoanId())
                                .repaymentScheduleId(repaymentSchedule.getId())
                                .paymentId(UUID.randomUUID().toString())
                                .repaymentDateAttempt(today)
                                .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
                                .status(RepaymentAttemptStatus.FAILED.name())
                                .cfPaymentId(null)
                                .cfSubscriptionId(null)
                                .paymentType("CHARGE")
                                .amount(repaymentSchedule.getRepaymentAmountExpected())
                                .discount(repaymentSchedule.getDiscount())
                                .description(ApplicationConstant.TRANSACTION_PAUSED_MESSAGE)
                                .partner(PartnerEnum.DECENTRO.name())
                                .build();

                        repaymentAttemptsRepository.save(attempts);

                        // Fetch the nearest ACTIVE repayment schedule
                        Optional<RepaymentSchedule> nearestSchedule = repaymentScheduleService.findNearestActiveSchedule(loans.getId());
                        LocalDate dueDate = nearestSchedule.map(RepaymentSchedule::getUpdatedDateExpected).orElse(null);
                        loans.setDueDate(dueDate);
                        loans = loansRepository.save(loans);

                    }
                } catch (ApplicationException ex) {
                    log.error("Exception occurred in payment scheduler : {} ", ex.toString());
                }
            }

        }

        log.info("Payment Scheduler end ...");

    }


    public void processDecentroPreDebitFlow(Loans loans, LineOfCredit lineOfCredit, RepaymentSchedule repaymentSchedule) throws ApplicationException {

        // Fetch all repayment schedules for the loan
        List<RepaymentSchedule> allRepaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loans.getId());
        
        // Check if there is any repayment schedule with repaymentDateExpected equal to loan start date
        if (loans.getStartDate() != null) {
            for (RepaymentSchedule schedule : allRepaymentSchedules) {
                if (schedule.getUpdatedDateExpected() != null && schedule.getUpdatedDateExpected().equals(loans.getStartDate())) {
                    // Check if the first payment status is not paid
                    if (!RepaymentStatus.PAID.name().equals(schedule.getStatus())
                            && !RepaymentStatus.SETTLED.name().equals(schedule.getStatus())) {
                        log.info("First payment is not completed, skipping the processing of repayment schedule with id: {}", repaymentSchedule.getId());
                        
                        // Update updatedAt to push this schedule to back of queue
                        repaymentSchedule.setRemarks("Waiting for first payment completion");
                        repaymentScheduleService.saveRepaymentScheduleObj(repaymentSchedule);
                        return;
                    }
                    break; // Found and checked the first payment, no need to continue loop
                }
            }
        }

        // Check if any previous repayment schedule is not paid
        for (RepaymentSchedule schedule : allRepaymentSchedules) {
            if (schedule.getUpdatedDateExpected() != null 
                && repaymentSchedule.getUpdatedDateExpected() != null
                && schedule.getUpdatedDateExpected().isBefore(repaymentSchedule.getUpdatedDateExpected())
                && !(RepaymentStatus.PAID.name().equals(schedule.getStatus()) ||
                    RepaymentStatus.FAILED.name().equals(schedule.getStatus()) ||
                    RepaymentStatus.CANCELLED.name().equals(schedule.getStatus()) ||
                    RepaymentStatus.SETTLED.name().equals(schedule.getStatus()))) {
                log.info("Previous repayment is in progress, skipping the predebit notification of current schedule. LoanId: {}, Current ScheduleId: {}, Previous ScheduleId: {}, Previous UpdatedDateExpected: {}", 
                        loans.getId(), repaymentSchedule.getId(), schedule.getId(), schedule.getUpdatedDateExpected());
                
                // Update updatedAt to push this schedule to back of queue
                repaymentSchedule.setRemarks("Waiting for previous payment completion");
                repaymentScheduleService.saveRepaymentScheduleObj(repaymentSchedule);
                return;
            }
        }

        List<InstallmentDiscount> installmentDiscounts = installmentDiscountRepository.findByLoanId(loans.getId());

        if(loans.getIsPostPaid().equals(Boolean.FALSE)) {

            LocalDate nextPaymentDate = dateUtils.nextScheduleDate(loans.getTenure(), repaymentSchedule.getRepaymentDateExpected());

            Sort sort = Sort.by(Sort.Order.desc("createdAt"));
            Pageable pageable = PageRequest.of(0, 1, sort);
            //Page<RepaymentSchedule> nextPaymentSchedulePage = repaymentScheduleRepository.findByOriginalDateAndLoanId(nextPaymentDate, loans.getId(),pageable);

            if((repaymentSchedule.getCreateNextRepayment() == null || repaymentSchedule.getCreateNextRepayment() == Boolean.TRUE)) {

                LocalDate updatedNextPaymentDate = nextPaymentDate;

                double discountAmount = 0D;

                if(discountUtils.isRecurringDiscount(loans.getDiscountCode())) {
                    discountAmount = repaymentSchedule.getDiscount().doubleValue();
                }

                SchedulePaymentDto schedulePaymentDto = null;
                List<SchedulePaymentDto> schedulePaymentDtos = new ArrayList<>();

                Double repaymentAmount = repaymentSchedule.getRepaymentAmountExpected().doubleValue();

                User lender = userRepository.findById(loans.getLenderId()).get();
                if(StringUtils.isNotEmpty(lender.getCategory()) && lender.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY) && loans.getSocietyFlatId() != null) {
                    nextPaymentDate = nextPaymentDate.withDayOfMonth(1);
                    updatedNextPaymentDate = updatedNextPaymentDate.withDayOfMonth(1);
                }

                while(repaymentAmount > 0) {
                    double applyDiscount = discountAmount > CHARGE_LIMIT ? discountAmount - (CHARGE_LIMIT - 1D) : discountAmount;
                    if (repaymentAmount.compareTo(CHARGE_LIMIT) > 0) {
                        schedulePaymentDto = SchedulePaymentDto.builder()
                                .amount(CHARGE_LIMIT)
                                .paymentDate(nextPaymentDate)
                                .updatedPaymentDate(updatedNextPaymentDate)
                                .discountAmount(applyDiscount)
                                .createNextPayment(Boolean.TRUE)
                                .build();

                    } else {
                        schedulePaymentDto = SchedulePaymentDto.builder()
                                .amount(repaymentAmount)
                                .paymentDate(nextPaymentDate)
                                .updatedPaymentDate(updatedNextPaymentDate)
                                .discountAmount(applyDiscount)
                                .createNextPayment(Boolean.TRUE)
                                .build();
                    }

                    repaymentAmount = repaymentAmount - CHARGE_LIMIT;
                    discountAmount = discountAmount - applyDiscount;
                    schedulePaymentDtos.add(schedulePaymentDto);
                }

                int i = repaymentScheduleService.getRepaymentsByLoanId(loans.getId()).size();

                for(SchedulePaymentDto dto : schedulePaymentDtos) {
                    repaymentScheduleService.createReceiveRepaymentSchedule(loans.getId(), dto, ++i, RepaymentStatus.ACTIVE, PartnerEnum.DECENTRO, loans.getSocietyFlatId());
                }

                Integer installmentCount = loans.getInstallmentCount() != null ? loans.getInstallmentCount() : 0;
                installmentCount++;
                loans.setInstallmentCount(installmentCount);
                loans = loansRepository.save(loans);

            }
        }

        String referenceId = UUID.randomUUID().toString();
        DateTimeFormatter CUSTOM_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate today = LocalDate.now();

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("reference_id", referenceId);
        requestBody.put("decentro_mandate_id", loans.getDecentroMandateId());
        requestBody.put("amount", repaymentSchedule.getRepaymentAmountExpected());
        requestBody.put("debit_date", repaymentSchedule.getUpdatedDateExpected().toString());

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
        headers.setAccept(java.util.Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("client_id", decentroRequestId);
        headers.set("client_secret", decentroRequestSecretKey);

        // Create HTTP entity
        HttpEntity<String> requestEntity = new HttpEntity<>(jsonRequest, headers);

        // Make the request
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<DecentroPreDebitNotificationResponse> response = null;

        DecentroTracker requestTracker = DecentroTracker.builder()
                .referenceId(referenceId)
                .loanId(loans.getId())
                .repaymentScheduleId(repaymentSchedule.getId())
                .decentroAction(DecentroActionEnum.PRE_DEBIT_REQUEST.name())
                .data(jsonRequest)
                .build();
        decentroTrackerRepository.save(requestTracker);

        try {
            response = restTemplate.exchange(decentroDebitNotificationUrl, HttpMethod.POST, requestEntity, DecentroPreDebitNotificationResponse.class);
        } catch (HttpClientErrorException e) {
            log.error("Third-party API Error - URL: {}, Status: {}, Response Body: {}", decentroDebitNotificationUrl, e.getStatusCode(), e.getResponseBodyAsString());
            sendDecentroErrorNotification("Third-party API Error in Decentro Pre Debit Notification", e);
            updateFailedRepaymentWithoutUpdatingDates(repaymentSchedule, null, FAILED_TO_REQUEST_PAYMENT, referenceId);
            return;
        } catch (HttpServerErrorException e) {
            log.error("Third-party Server Error - URL: {}, Status: {}, Response Body: {}", decentroDebitNotificationUrl, e.getStatusCode(), e.getResponseBodyAsString());
            sendDecentroErrorNotification("Third-party Server Error in Decentro Pre Debit Notification", e);
            updateFailedRepaymentWithoutUpdatingDates(repaymentSchedule, null, FAILED_TO_REQUEST_PAYMENT, referenceId);
            return;
        } catch (RestClientException ex) {
            log.error("Failed to initiate payment Request : {} ", ex.getMessage());
            sendDecentroErrorNotification("Third-party Server Error in Decentro Pre Debit Notification", ex);
            updateFailedRepaymentWithoutUpdatingDates(repaymentSchedule, null, FAILED_TO_REQUEST_PAYMENT, referenceId);
            return;
        }

        // Print response
        log.info("Decentro Pre-Debit Response Code: {} ", response.getStatusCode().value());
        log.info("Decentro Pre-Debit Response Body: {}", response.getBody());

        if (response.getStatusCode().value() != 200) {
            updateFailedRepaymentWithoutUpdatingDates(repaymentSchedule, null, FAILED_TO_REQUEST_PAYMENT, referenceId);
            sendDecentroErrorNotification("Third-party Server Error in Decentro Pre Debit Notification", new Exception("Response code is not 200"));
            log.error("Subscription PDN not created with error code : {} ", response.getStatusCode().value());
            throw new ApplicationException("Subscription charge not initiated", HttpStatus.INTERNAL_SERVER_ERROR);
        } else if(response.getBody() == null || response.getBody().getData() == null || response.getBody().getData().getNotificationDetail() == null) {
            log.error("Subscription PDN not created because of : {} ", response.getBody());
            updateFailedRepaymentWithoutUpdatingDates(repaymentSchedule, null, FAILED_TO_REQUEST_PAYMENT, referenceId);
            sendDecentroErrorNotification("Third-party Server Error in Decentro Pre Debit Notification", new Exception("Response body is null"));
            throw new ApplicationException("Subscription charge not initiated", HttpStatus.INTERNAL_SERVER_ERROR);
        } else if(!response.getBody().getData().getNotificationDetail().getNotificationStatus().equals("SUCCESS")) {
            log.error("Subscription PDN not created because of : {} ", response.getBody());
            updateFailedRepaymentWithoutUpdatingDates(repaymentSchedule, null, response.getBody().getMessage(), referenceId);
            sendDecentroErrorNotification("Third-party Server Error in Decentro Pre Debit Notification", new Exception("Response notification status is not SUCCESS"));
            throw new ApplicationException("Subscription charge not initiated", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        String trackerResponse;
        try {
            trackerResponse = objectMapper.writeValueAsString(response.getBody());
        } catch (Exception e) {
            throw new RuntimeException("Error converting request to JSON", e);
        }

        DecentroTracker responseTracker = DecentroTracker.builder()
                .referenceId(referenceId)
                .loanId(loans.getId())
                .repaymentScheduleId(repaymentSchedule.getId())
                .decentroAction(DecentroActionEnum.PRE_DEBIT_RESPONSE.name())
                .data(trackerResponse)
                .build();
        decentroTrackerRepository.save(responseTracker);

        LocalDateTime now = LocalDateTime.now();


        RepaymentAttempts attempts = RepaymentAttempts.builder()
                .loanId(repaymentSchedule.getLoanId())
                .repaymentScheduleId(repaymentSchedule.getId())
                .paymentId(null)
                .repaymentDateAttempt(today)
                .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
                .status(RepaymentAttemptStatus.INITIATED.name())
                .cfPaymentId(null)
                .cfSubscriptionId(null)
                .paymentType("CHARGE")
                .amount(repaymentSchedule.getRepaymentAmountExpected())
                .discount(repaymentSchedule.getDiscount())
                .description(null)
                .decentroReferenceId(referenceId)
                .decentroPresentationId(response.getBody().getData().getNotificationDetail().getPresentationSequenceId())
                .decentroPresentationTime(now.plusDays(1L)) // add tomorrow's date with current time to present the presentation request.
                .partner(PartnerEnum.DECENTRO.name())
                .build();

        repaymentAttemptsRepository.save(attempts);

        repaymentSchedule.setStatus(RepaymentStatus.INITIATED.name());
        repaymentSchedule.setCashFreePaymentId(null);
        repaymentSchedule.setCashFreeMerchantTrxId(null);
        repaymentSchedule.setDecentroReferenceId(referenceId);
        repaymentSchedule.setDecentroPresentationId(response.getBody().getData().getNotificationDetail().getPresentationSequenceId());
        repaymentSchedule.setRetryCount(repaymentSchedule.getRetryCount() != null ? repaymentSchedule.getRetryCount() + 1 : 0);
        repaymentScheduleRepository.save(repaymentSchedule);

        // Send pre-debit SMS notification to merchant (borrower)
        try {
            User borrower = userRepository.findById(loans.getBorrowerId()).get();
            User lender = userRepository.findById(loans.getLenderId()).get();

            if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                // Get lender owner's business name if lender has an owner
                String lenderOwnerBusinessName = "";
                if (lender.getOwnerId() != null) {
                    try {
                        User lenderOwner = userRepository.findById(lender.getOwnerId()).orElse(null);
                        if (lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getBusinessName())) {
                            lenderOwnerBusinessName = lenderOwner.getBusinessName();
                        }
                    } catch (Exception ex) {
                        log.warn("Error fetching lender owner for lender ID: {}", lender.getId(), ex);
                    }
                }
                
                // Fallback to lender's own business name or first name
                if (StringUtils.isEmpty(lenderOwnerBusinessName)) {
                    lenderOwnerBusinessName = StringUtils.isNotEmpty(lender.getBusinessName()) 
                        ? lender.getBusinessName() : lender.getFirstName();
                }

                boolean preDebitSmsResult = smsService.preDebitMerchantSms(
                    borrower.getPhoneNumber(),
                    repaymentSchedule.getRepaymentAmountExpected(),
                    lenderOwnerBusinessName,
                    repaymentSchedule.getUpdatedDateExpected(),
                    null
                );
                
                log.info("Pre-debit merchant SMS sent to borrower {}: {}", 
                    borrower.getPhoneNumber(), preDebitSmsResult ? "SUCCESS" : "FAILED");
                
                // Send Firebase notification to borrower
                try {
                    Map<String, String> params = new HashMap<>();
                    params.put("transactionId", loans.getId().toString());
                    
                    firebaseNotificationService.sendFcm(
                        borrower.getId(),
                        "Payment due soon",
                        "₹" + repaymentSchedule.getRepaymentAmountExpected() + " to " + lenderOwnerBusinessName + " on " + repaymentSchedule.getUpdatedDateExpected() + ". Will be auto-deducted.",
                        "TransactionLog",
                        params
                    );
                    log.info("Firebase notification sent to borrower {}", borrower.getId());
                } catch (Exception fcmEx) {
                    log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
                }
            } else {
                log.warn("Borrower phone number is empty for loan: {}", loans.getId());
            }
        } catch (Exception smsEx) {
            log.error("Error sending pre-debit SMS for loan: {}", loans.getId(), smsEx);
        }

    }


    public void updateFailedRepayment(RepaymentSchedule repaymentSchedule, String merchantTrxId, String description, String referenceId) {

        LocalDate today = LocalDate.now();
        Pageable nextDatePageable = PageRequest.of(0, 1);

        LocalDate paymentDate = repaymentSchedule.getUpdatedDateExpected();
        int dateCounter = 1;
        LocalDate nextPaymentDate = null;
        while(true) {
            nextPaymentDate = paymentDate.plusDays(dateCounter++);
            Page<RepaymentSchedule> repaymentSchedulePage = repaymentScheduleRepository.findByDateAndLoanId(nextPaymentDate, repaymentSchedule.getLoanId(), nextDatePageable);
            if(CollectionUtils.isEmpty(repaymentSchedulePage.getContent())) {
                break;
            }
        }

        repaymentSchedule.setUpdatedDateExpected(nextPaymentDate);
        repaymentSchedule.setStatus(RepaymentStatus.FAILED.name());
        repaymentSchedule = repaymentScheduleRepository.save(repaymentSchedule);


        Loans loans = loansRepository.findById(repaymentSchedule.getLoanId()).get();
        loans.setStatus(LoanStatus.FAILED.name());
        loans = loansRepository.save(loans);

        RepaymentAttempts attempts = RepaymentAttempts.builder()
                .loanId(repaymentSchedule.getLoanId())
                .repaymentScheduleId(repaymentSchedule.getId())
                .paymentId(merchantTrxId)
                .repaymentDateAttempt(today)
                .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
                .status(RepaymentAttemptStatus.FAILED.name())
                .cfPaymentId(null)
                .cfSubscriptionId(null)
                .paymentType("CHARGE")
                .amount(repaymentSchedule.getRepaymentAmountExpected())
                .discount(repaymentSchedule.getDiscount())
                .description(description)
                .decentroPresentationId(null)
                .decentroReferenceId(referenceId)
                .partner(PartnerEnum.DECENTRO.name())
                .build();
        repaymentAttemptsRepository.save(attempts);

        // Fetch the nearest ACTIVE repayment schedule
        Optional<RepaymentSchedule> nearestSchedule = repaymentScheduleService.findNearestActiveSchedule(loans.getId());
        LocalDate dueDate = nearestSchedule.map(RepaymentSchedule::getUpdatedDateExpected).orElse(null);
        loans.setDueDate(dueDate);
        loans = loansRepository.save(loans);

    }


    public void updateFailedRepaymentWithoutUpdatingDates(RepaymentSchedule repaymentSchedule, String merchantTrxId, String description, String referenceId) {

        LocalDate today = LocalDate.now();

        RepaymentAttempts attempts = RepaymentAttempts.builder()
                .loanId(repaymentSchedule.getLoanId())
                .repaymentScheduleId(repaymentSchedule.getId())
                .paymentId(merchantTrxId)
                .repaymentDateAttempt(today)
                .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
                .status(RepaymentAttemptStatus.FAILED.name())
                .cfPaymentId(null)
                .cfSubscriptionId(null)
                .paymentType("CHARGE")
                .amount(repaymentSchedule.getRepaymentAmountExpected())
                .discount(repaymentSchedule.getDiscount())
                .description(description)
                .decentroPresentationId(null)
                .decentroReferenceId(referenceId)
                .partner(PartnerEnum.DECENTRO.name())
                .build();
        repaymentAttemptsRepository.save(attempts);
    }

    /**
     * Helper method to send error notifications for Decentro API failures
     * @param errorTitle The title/subject of the error notification
     * @param exception The exception that occurred
     */
    private void sendDecentroErrorNotification(String errorTitle, Exception exception) {
        emailService.sendErrorNotification(
            "ops@example.com",
            errorTitle,
            exception,
            "production-server-1",
            "Production",
            "DecentroPreDebitScheduler"
        );
    }

}
