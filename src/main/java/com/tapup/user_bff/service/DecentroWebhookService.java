package com.tapup.user_bff.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tapup.user_bff.app_enum.*;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.decentro.request.DecentroRefundRequest;
import com.tapup.user_bff.dto.decentro.response.DecentroMandateResponse;
import com.tapup.user_bff.dto.decentro.response.DecentroPresentationResponse;
import com.tapup.user_bff.dto.decentro.response.DecentroRefundResponse;
import com.tapup.user_bff.dto.decentro.response.MandateCallbackResponse;
import com.tapup.user_bff.dto.decentro.webhook.PresentationCallback;
import com.tapup.user_bff.dto.decentro.webhook.RegistrationStatus;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.model.program.UserBonus;
import com.tapup.user_bff.repository.*;
import com.tapup.user_bff.utils.DateUtils;
import com.tapup.user_bff.utils.DiscountUtils;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class DecentroWebhookService {


    private final LineOfCreditService lineOfCreditService;
    private final LoanService loanService;
    private final RepaymentScheduleService repaymentScheduleService;
    private final RepaymentScheduleRepository repaymentScheduleRepository;
    private final UserRepository userRepository;
    private final RepaymentAttemptsRepository repaymentAttemptsRepository;
    private final LoansStagesService loansStagesService;
    private final InstallmentDiscountRepository installmentDiscountRepository;
    private final SocietyService societyService;
    private final SocietyDetailsRepository societyDetailsRepository;

    private final HttpService httpService;

    private final DateUtils dateUtils;
    private final DiscountUtils discountUtils;

    private final DecentroTrackerRepository decentroTrackerRepository;
    private final EmailService emailService;
    private final SocietyFlatsRepository societyFlatsRepository;
    private final UserBonusService userBonusService;
    private final UserSettingsRepository userSettingsRepository;
    private final LoanApprovalRepository loanApprovalRepository;
    private final LoansRepository loansRepository;
    private final SubscriptionDetailsService subscriptionDetailsService;
    private final SmsService smsService;
    private final FirebaseNotificationService firebaseNotificationService;

    @Value("${decentro.debit.presentation}")
    private String decentroDebitPresentationUrl;

    @Value("${decentro.request.id}")
    private String decentroRequestId;

    @Value("${decentro.request.secret.key}")
    private String decentroRequestSecretKey;

    @Value("${decentro.refund}")
    private String decentroRefundUrl;


    @Autowired
    public DecentroWebhookService(LineOfCreditService lineOfCreditService, LoanService loanService,
                                  RepaymentScheduleService repaymentScheduleService, RepaymentScheduleRepository repaymentScheduleRepository,
                                  UserRepository userRepository,
                                  RepaymentAttemptsRepository repaymentAttemptsRepository, LoansStagesService loansStagesService,
                                  InstallmentDiscountRepository installmentDiscountRepository, HttpService httpService,
                                  DateUtils dateUtils, DiscountUtils discountUtils,
                                  DecentroTrackerRepository decentroTrackerRepository, SocietyService societyService,
                                  SocietyDetailsRepository societyDetailsRepository, EmailService emailService, SocietyFlatsRepository societyFlatsRepository,
                                  UserBonusService userBonusService, UserSettingsRepository userSettingsRepository,
                                  LoanApprovalRepository loanApprovalRepository, LoansRepository loansRepository,
                                  SubscriptionDetailsService subscriptionDetailsService, SmsService smsService,
                                  FirebaseNotificationService firebaseNotificationService) {
        this.lineOfCreditService = lineOfCreditService;
        this.loanService = loanService;
        this.repaymentScheduleService = repaymentScheduleService;
        this.repaymentScheduleRepository = repaymentScheduleRepository;
        this.userRepository = userRepository;
        this.repaymentAttemptsRepository = repaymentAttemptsRepository;
        this.loansStagesService = loansStagesService;
        this.installmentDiscountRepository = installmentDiscountRepository;
        this.httpService = httpService;
        this.dateUtils = dateUtils;
        this.discountUtils = discountUtils;
        this.decentroTrackerRepository = decentroTrackerRepository;
        this.societyService = societyService;
        this.societyDetailsRepository = societyDetailsRepository;
        this.emailService = emailService;
        this.societyFlatsRepository = societyFlatsRepository;
        this.userBonusService = userBonusService;
        this.userSettingsRepository = userSettingsRepository;
        this.loanApprovalRepository = loanApprovalRepository;
        this.loansRepository = loansRepository;
        this.subscriptionDetailsService = subscriptionDetailsService;
        this.smsService = smsService;
        this.firebaseNotificationService = firebaseNotificationService;
    }

    public DecentroTracker processDecentroSubscriptionUpdate(RegistrationStatus request) {

        String currentStatus = request.getMandateStatus();
        LocalDate today = LocalDate.now();

        if(StringUtils.isEmpty(currentStatus)) {
            log.info("Incoming event not to be used");
            return null;
        }

        String decentroReferenceId = request.getReferenceId();
        String decentroMandateId = request.getDecentroMandateId();
        DecentroTracker callbackTracker = null;


        try {

            Loans loan = loanService.getLoansByDecentroMandateId(decentroMandateId).get();
            User lender = userRepository.findById(loan.getLenderId()).get();
            User borrower = userRepository.findById(loan.getBorrowerId()).get();

            String borrowerName = borrower.getFirstName();

            if(StringUtils.isNotEmpty(borrower.getLastName()))
                borrowerName = borrowerName + " " + borrower.getLastName();

            log.info("processDecentroSubscriptionUpdate Loan Id : {}", loan.getId());


            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            String jsonResponse;
            try {
                jsonResponse = objectMapper.writeValueAsString(request);
            } catch (Exception e) {
                throw new RuntimeException("Error converting request to JSON", e);
            }
            callbackTracker = DecentroTracker.builder()
                    .referenceId(decentroReferenceId)
                    .loanId(loan.getId())
                    .decentroAction(DecentroActionEnum.MANDATE_CALLBACK.name())
                    .data(jsonResponse)
                    .build();
            callbackTracker = decentroTrackerRepository.save(callbackTracker);

            if(currentStatus.equals("ACTIVE")) {

                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());
                Collections.sort(repaymentSchedules);
                BigDecimal rewards = BigDecimal.ZERO;

                if(loan.getStatus().equals(LoanStatus.PAUSED.name())) {

                    loan.setStatus(LoanStatus.ACTIVE.name());
                    loan = loanService.saveLoansObj(loan);
                    loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

                    for (RepaymentSchedule schedule : repaymentSchedules) {
                        if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())
                                && schedule.getUpdatedDateExpected().isAfter(today)) {
                            schedule.setStatus(RepaymentStatus.ACTIVE.name());
                            schedule.setDecentroPresentationId(null);
                            schedule.setDecentroReferenceId(null);
                            repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                        }
                    }
                }

                if(loan.getStatus().equals(LoanStatus.INITIALIZED.name())) {

                    loan.setStatus(LoanStatus.ACTIVE.name());
                    loan.setBorrowerUpi(request.getPayerVpa());
                    loan = loanService.saveLoansObj(loan);
                    loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

                    // Check if lender has ownerId and fetch UserSettings accordingly
                    Optional<UserSettings> userSettingsOptional;
                    if (lender.getOwnerId() != null) {
                        // If lender has ownerId, fetch UserSettings by ownerId
                        userSettingsOptional = userSettingsRepository.findByUserId(lender.getOwnerId());
                        log.info("Fetching UserSettings for lender ownerId: {}", lender.getOwnerId());
                    } else {
                        // If ownerId is null, fetch UserSettings by lender primary id
                        userSettingsOptional = userSettingsRepository.findByUserId(lender.getId());
                        log.info("Fetching UserSettings for lender primary id: {}", lender.getId());
                    }
                    
                    if (userSettingsOptional.isPresent()) {
                        UserSettings userSettings = userSettingsOptional.get();
                        log.info("UserSettings found for loan {}: newCustomerRequireApproval={}, alwaysRequireApproval={}, autoApproval={}, firstPaymentNotification={}", 
                            loan.getId(), userSettings.getNewCustomerRequireApproval(), userSettings.getAlwaysRequireApproval(), 
                            userSettings.getAutoApproval(), userSettings.getFirstPaymentNotification());
                        
                        // Check if newCustomerRequireApproval is not null and true
                        if (userSettings.getNewCustomerRequireApproval() != null && userSettings.getNewCustomerRequireApproval()) {
                            log.info("First payment requires approval for loan: {}", loan.getId());

                            // Check loan count for borrower-lender combination with ACTIVE, PAID, SETTLED statuses
                            List<String> statuses = Arrays.asList(LoanStatus.ACTIVE.name(), LoanStatus.PAID.name(), LoanStatus.SETTLED.name());
                            Long loanCount = loansRepository.countLoansByBorrowerAndLenderAndStatuses(
                                    loan.getBorrowerId(), loan.getLenderId(), statuses);

                            log.info("Loan count for borrower {} and lender {} with statuses {}: {}",
                                    loan.getBorrowerId(), loan.getLenderId(), statuses, loanCount);

                            // Only create LoanApproval and update loan if count <= 1 or null
                            if (loanCount == null || loanCount <= 1) {
                                log.info("Creating LoanApproval for new customer relationship - loan count: {}", loanCount);

                                // Create LoanApproval entry
                                LocalDate approvalDate = LocalDate.now().plusDays(15);
                                LoanApproval loanApproval = LoanApproval.builder()
                                        .loanId(loan.getId())
                                        .isApproved(false)
                                        .lastApprovalDate(approvalDate)
                                        .context("New Customer")
                                        .isProcessed(Boolean.FALSE)
                                        .build();

                                loanApprovalRepository.save(loanApproval);
                                log.info("Created LoanApproval entry for loan: {} with approval date: {}", loan.getId(), approvalDate);

                                // Mark loan.isApproved as false
                                loan.setIsApproved(false);
                                loan = loanService.saveLoansObj(loan);
                                log.info("Set loan.isApproved to false for loan: {}", loan.getId());
                            }
                            log.info("Skipping LoanApproval creation - existing customer with {} loans", loanCount);
                        }
                        else if (userSettings.getAlwaysRequireApproval() != null && userSettings.getAlwaysRequireApproval()){
                                // Create LoanApproval entry
                                LocalDate approvalDate = LocalDate.now().plusDays(15);
                                LoanApproval loanApproval = LoanApproval.builder()
                                        .loanId(loan.getId())
                                        .isApproved(false)
                                        .lastApprovalDate(approvalDate)
                                        .context("New Customer")
                                        .isProcessed(Boolean.FALSE)
                                        .build();

                                loanApprovalRepository.save(loanApproval);
                                log.info("Created LoanApproval entry for loan: {} with approval date: {}", loan.getId(), approvalDate);

                                // Mark loan.isApproved as false
                                loan.setIsApproved(false);
                                loan = loanService.saveLoansObj(loan);
                                log.info("Set loan.isApproved to false for loan: {}", loan.getId());

                            }

                    } else {
                        log.info("No UserSettings found for lender id/ownerId for loan: {}", loan.getId());
                    }

                    userBonusService.createUserBonus(null, loan.getId(), ProgramType.PARTNER_PROGRAM.name(), null);

                    for (RepaymentSchedule schedule : repaymentSchedules) {
                        if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())) {
                            schedule.setStatus(RepaymentStatus.ACTIVE.name());
                            repaymentScheduleService.saveRepaymentScheduleObj(schedule);

                            rewards = rewards.add(schedule.getDiscount());
                        }
                    }

                    // Fetch the nearest ACTIVE repayment schedule
                    Optional<RepaymentSchedule> nearestSchedule = repaymentScheduleService.findNearestActiveSchedule(loan.getId());
                    LocalDate dueDate = nearestSchedule.map(RepaymentSchedule::getUpdatedDateExpected).orElse(null);
                    loan.setDueDate(dueDate);
                    loanService.saveLoansObj(loan);

                    // Send mandate approved SMS to merchant (borrower)
                    try {
                        if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                            String supplierOwnerBusinessName = StringUtils.isNotEmpty(lender.getBusinessName()) 
                                ? lender.getBusinessName() : lender.getFirstName();
                            LocalDate paymentDate = dueDate != null ? dueDate : loan.getDeliveryDate();
                            
                            boolean smsResult = smsService.mandateApprovedMerchantSms(
                                borrower.getPhoneNumber(),
                                loan.getLoanAmount(),
                                supplierOwnerBusinessName,
                                paymentDate,
                                null
                            );
                            
                            log.info("Mandate approved merchant SMS sent to borrower {}: {}", 
                                borrower.getPhoneNumber(), smsResult ? "SUCCESS" : "FAILED");
                            
                            // Send Firebase notification to borrower
                            try {
                                Map<String, String> params = new HashMap<>();
                                params.put("transactionId", loan.getId().toString());
                                
                                firebaseNotificationService.sendFcm(
                                    borrower.getId(),
                                    "Payment setup approved",
                                    "You approved ₹" + loan.getLoanAmount() + " to " + supplierOwnerBusinessName + ". No deduction now (₹1 verification only). Payment on " + paymentDate + ".",
                                    "TransactionLog",
                                    params
                                );
                                log.info("Firebase notification sent to borrower {}", borrower.getId());
                            } catch (Exception fcmEx) {
                                log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
                            }
                        } else {
                            log.warn("Borrower phone number is empty for loan: {}", loan.getId());
                        }
                    } catch (Exception smsEx) {
                        log.error("Error sending mandate approved merchant SMS for loan: {}", loan.getId(), smsEx);
                    }

                    // Send mandate approved SMS to supplier (lender)
                    try {
                        if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                            String buyerBusinessName = loan.getBorrowerBusinessName();

                            if(StringUtils.isEmpty(buyerBusinessName) || buyerBusinessName.equalsIgnoreCase("null"))
                                buyerBusinessName = StringUtils.isNotEmpty(borrower.getBusinessName())
                                        ? borrower.getBusinessName() : borrowerName;

                            if(StringUtils.isEmpty(buyerBusinessName) || buyerBusinessName.equalsIgnoreCase("null"))
                                buyerBusinessName = "Customer";

                            LocalDate paymentDate = dueDate != null ? dueDate : loan.getDeliveryDate();
                            
                            boolean supplierSmsResult = smsService.mandateApprovedSupplierSms(
                                lender.getPhoneNumber(),
                                buyerBusinessName,
                                loan.getLoanAmount(),
                                paymentDate,
                                null
                            );
                            
                            log.info("Mandate approved supplier SMS sent to lender {}: {}", 
                                lender.getPhoneNumber(), supplierSmsResult ? "SUCCESS" : "FAILED");
                            
                            // Send Firebase notification to lender
                            try {
                                Map<String, String> params = new HashMap<>();
                                params.put("transactionId", loan.getId().toString());
                                
                                firebaseNotificationService.sendFcm(
                                    lender.getId(),
                                    "Buyer approved",
                                    buyerBusinessName + " approved future payment of ₹" + loan.getLoanAmount() + ". Payment on " + paymentDate + ".",
                                    "TransactionLog",
                                    params
                                );
                                log.info("Firebase notification sent to lender {}", lender.getId());
                            } catch (Exception fcmEx) {
                                log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                            }
                        } else {
                            log.warn("Lender phone number is empty for loan: {}", loan.getId());
                        }
                    } catch (Exception smsEx) {
                        log.error("Error sending mandate approved supplier SMS for loan: {}", loan.getId(), smsEx);
                    }

                    if(loan.getSocietyFlatId() != null) {
                        log.info("Setting society tenantId : {} , in society flatId : {} ", loan.getBorrowerId(), loan.getSocietyFlatId());
                        societyService.updateSocietyFlatTenant(loan.getSocietyFlatId(), loan.getBorrowerId(), loan.getId(), borrowerName);

                        Optional<SocietyDetails> societyDetailsOptional = societyDetailsRepository.findByAdminId(loan.getLenderId());
                        if(societyDetailsOptional.isPresent()) {
                            SocietyDetails societyDetails = societyDetailsOptional.get();
                            int onboardedUsers = societyDetails.getOnboardedUsers();
                            onboardedUsers++;
                            societyDetails.setOnboardedUsers(onboardedUsers);

                            BigDecimal usedBudget = societyDetails.getUsedBudget();
                            usedBudget = usedBudget.add(rewards);
                            societyDetails.setUsedBudget(usedBudget);

                            societyDetailsRepository.save(societyDetails);
                        }
                    }

                    if(loan.getIsPostPaid().equals(Boolean.FALSE)) {

                        if (!CollectionUtils.isEmpty(repaymentSchedules)) {

                            for (RepaymentSchedule obj : repaymentSchedules) {
                                if (obj.getStatus().equals(RepaymentStatus.INITIALIZED.name())) {
                                    obj.setStatus(RepaymentStatus.ACTIVE.name());
                                    repaymentScheduleService.saveRepaymentScheduleObj(obj);
                                }
                            }

                            repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());
                            Collections.sort(repaymentSchedules);

                            RepaymentSchedule repaymentSchedule = repaymentSchedules.get(0);

                            // only raise presentation if first payment date is today

                            if(repaymentSchedule.getUpdatedDateExpected().equals(today)) {

                                String decentroPaymentReferenceId = UUID.randomUUID().toString();
                                repaymentSchedule.setDecentroReferenceId(decentroPaymentReferenceId);
                                repaymentSchedule.setStatus(RepaymentStatus.INITIATED.name());


                                Map<String, Object> requestBody = new HashMap<>();
                                requestBody.put("reference_id", decentroPaymentReferenceId);
                                requestBody.put("decentro_mandate_id", decentroMandateId);
                                requestBody.put("purpose_message", "Payment From " + borrower.getFirstName() + " to " + lender.getFirstName());


                                String url = decentroDebitPresentationUrl;

                                // Convert request body to JSON
                                String jsonRequest1;
                                try {
                                    jsonRequest1 = objectMapper.writeValueAsString(requestBody);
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
                                HttpEntity<String> requestEntity = new HttpEntity<>(jsonRequest1, headers1);


                                DecentroTracker requestTracker = DecentroTracker.builder()
                                        .referenceId(decentroReferenceId)
                                        .loanId(loan.getId())
                                        .repaymentScheduleId(repaymentSchedule.getId())
                                        .decentroAction(DecentroActionEnum.PRESENTATION_REQUEST.name())
                                        .data(jsonRequest1)
                                        .build();
                                decentroTrackerRepository.save(requestTracker);

                                // Make the request
                                RestTemplate restTemplate = new RestTemplate();
                                ResponseEntity<DecentroPresentationResponse> response = restTemplate.exchange(decentroDebitPresentationUrl, HttpMethod.POST, requestEntity, DecentroPresentationResponse.class);

                                // Print response
                                log.info("Response Code: {} ", response.getStatusCode().value());
                                log.info("Response Body: {}", response.getBody());


                                if (response.getStatusCode().value() == 200 && response.getBody() != null) {
                                    repaymentSchedule.setStatus(RepaymentStatus.INITIATED.name());
                                    repaymentSchedule.setDecentroPresentationId(response.getBody().getData().getPresentationSequenceId());
                                    repaymentScheduleService.saveRepaymentScheduleObj(repaymentSchedule);


                                    RepaymentAttempts attempts = RepaymentAttempts.builder()
                                            .loanId(repaymentSchedule.getLoanId())
                                            .repaymentScheduleId(repaymentSchedule.getId())
                                            .paymentId(null)
                                            .repaymentDateAttempt(today)
                                            .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
                                            .status(RepaymentAttemptStatus.PRESENTED.name())
                                            .cfPaymentId(null)
                                            .cfSubscriptionId(null)
                                            .paymentType("CHARGE")
                                            .amount(repaymentSchedule.getRepaymentAmountExpected())
                                            .discount(repaymentSchedule.getDiscount())
                                            .description(null)
                                            .decentroPresentationId(response.getBody().getData().getPresentationSequenceId())
                                            .decentroReferenceId(decentroPaymentReferenceId)
                                            .partner(PartnerEnum.DECENTRO.name())
                                            .build();

                                    repaymentAttemptsRepository.save(attempts);


                                    String trackerResponse;
                                    try {
                                        trackerResponse = objectMapper.writeValueAsString(response.getBody());
                                    } catch (Exception e) {
                                        throw new RuntimeException("Error converting request to JSON", e);
                                    }
                                    DecentroTracker responseTracker = DecentroTracker.builder()
                                            .referenceId(decentroReferenceId)
                                            .loanId(loan.getId())
                                            .repaymentScheduleId(repaymentSchedule.getId())
                                            .decentroTransactionId(response.getBody().getDecentroTxnId())
                                            .decentroAction(DecentroActionEnum.PRESENTATION_RESPONSE.name())
                                            .data(trackerResponse)
                                            .build();
                                    decentroTrackerRepository.save(responseTracker);

                                }



                    /*
                        For pre-paid/recurring subscriptions created with coupons where we have created multiple repayments schedules already as per last applied coupon
                     */
                                if (repaymentSchedules.size() > 1) {
                                    for (RepaymentSchedule obj : repaymentSchedules) {
                                        if (obj.getStatus().equals(RepaymentStatus.INITIALIZED.name())) {
                                            obj.setStatus(RepaymentStatus.ACTIVE.name());
                                            repaymentScheduleService.saveRepaymentScheduleObj(obj);
                                        }
                                    }
                                }
                    /*
                    For all other scenarios where there is no next repayments i.e. only one exists. so we need to create next one which is copy of presentation hit

                    This becomes OBSOLETE as we are creating 2 set of schedules now
                    `*/
                                else {
                                    List<InstallmentDiscount> installmentDiscounts = installmentDiscountRepository.findByLoanId(loan.getId());
                                    Double discountAmount = 0D;

                                    if (discountUtils.isMembershipDiscount(loan.getDiscountCode())) {
                                        for (InstallmentDiscount obj : installmentDiscounts) {
                                            if (Objects.equals(obj.getInstallmentNumber(), loan.getInstallmentCount())) {
                                                discountAmount = obj.getDiscountAmount();
                                                obj.setIsApplied(Boolean.TRUE);
                                                installmentDiscountRepository.save(obj);
                                                break;
                                            }
                                        }
                                    } else if (discountUtils.isRecurringDiscount(loan.getDiscountCode())) {
//                                    Double loanAmount = loan.getLoanAmount().doubleValue();
//                                    Double chargeAmount = loanAmount.compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT : loanAmount;
//                                    discountAmount = discountUtils.calculateDiscountAmountWithoutValidation(loan.getDiscountCode(), chargeAmount);

                                        // we are setting discount to same as current processed schedule as this is already calculated.
                                        discountAmount = repaymentSchedule.getDiscount().doubleValue();

                                    }


                                    LocalDate payDate = dateUtils.nextScheduleDate(loan.getTenure(), repaymentSchedule.getUpdatedDateExpected());
                                    LocalDate nextScheduleDate = dateUtils.nextScheduleDate(loan.getTenure(), repaymentSchedule.getRepaymentDateExpected());

                                    SchedulePaymentDto schedulePaymentDto = SchedulePaymentDto.builder()
                                            .amount(repaymentSchedule.getRepaymentAmountExpected().doubleValue())
                                            .paymentDate(nextScheduleDate)
                                            .updatedPaymentDate(payDate)
                                            .discountAmount(discountAmount)
                                            .createNextPayment(Boolean.FALSE)
                                            .build();

                                    repaymentScheduleService.createReceiveRepaymentSchedule(loan.getId(), schedulePaymentDto, repaymentSchedules.size() + 1, RepaymentStatus.ACTIVE, PartnerEnum.DECENTRO, loan.getSocietyFlatId());

                                    Integer installmentCount = loan.getInstallmentCount() != null ? loan.getInstallmentCount() : 0;
                                    installmentCount++;
                                    loan.setInstallmentCount(installmentCount);
                                    loan = loanService.saveLoansObj(loan);
                                }
                            }
                        }
                    }

                }
            } else if(currentStatus.equals("CANCELLED")
                    || currentStatus.equals("CUSTOMER_CANCELLED")
                    || currentStatus.equals("REVOKED")) {

                // handle scenario where user has marked the loan as paid by cash and we cancel cashfree subscription
                // here we don't want to cancel our loans rather keep them as PAID  REVOKED
                if (!loan.getStatus().equals(LoanStatus.PAID.name())
                        && !loan.getStatus().equals(LoanStatus.SETTLED.name())
                        && !loan.getStatus().equals(LoanStatus.CANCELLED.name())
                        && !loan.getStatus().equals(LoanStatus.EXPIRED.name())) {
                    loan.setStatus(LoanStatus.CANCELLED.name());
                    loan.setDueDate(null);
                    loan = loanService.saveLoansObj(loan);
                    loansStagesService.createLoanStage(loan.getId(), loan.getStatus());
                    userBonusService.updateUserBonusStatusByLoanId(loan.getId(), BonusStatus.CANCELLED);

                    // Send mandate cancelled SMS notifications
                    try {
                        String merchantBusinessName = StringUtils.isNotEmpty(loan.getBorrowerBusinessName()) 
                            ? loan.getBorrowerBusinessName() : borrower.getFirstName();

                        // Send SMS to merchant (borrower)
                        if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                            boolean merchantSmsResult = smsService.mandateCancelledByMerchantTpapMerchantSms(
                                borrower.getPhoneNumber(),
                                merchantBusinessName,
                                loan.getLoanAmount(),
                                null
                            );
                            log.info("Mandate cancelled merchant SMS sent to borrower {}: {}", 
                                borrower.getPhoneNumber(), merchantSmsResult ? "SUCCESS" : "FAILED");
                            
                            // Send Firebase notification to borrower  -- Not needed
//                            try {
//                                Map<String, String> params = new HashMap<>();
//                                params.put("transactionId", loan.getId().toString());
//
//                                firebaseNotificationService.sendFcm(
//                                    borrower.getId(),
//                                    "Buyer cancelled setup",
//                                    merchantBusinessName + " cancelled future payment of ₹" + loan.getLoanAmount() + " in UPI app.",
//                                    "TransactionLog",
//                                    params
//                                );
//                                log.info("Firebase notification sent to borrower {}", borrower.getId());
//                            } catch (Exception fcmEx) {
//                                log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
//                            }
                        } else {
                            log.warn("Borrower phone number is empty for cancelled loan: {}", loan.getId());
                        }

                        // Send SMS to supplier (lender)
                        if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                            boolean supplierSmsResult = smsService.mandateCancelledByMerchantTpapSupplierSms(
                                lender.getPhoneNumber(),
                                merchantBusinessName,
                                loan.getLoanAmount(),
                                null
                            );
                            log.info("Mandate cancelled supplier SMS sent to lender {}: {}", 
                                lender.getPhoneNumber(), supplierSmsResult ? "SUCCESS" : "FAILED");
                            
                            // Send Firebase notification to lender
                            try {
                                Map<String, String> params = new HashMap<>();
                                params.put("transactionId", loan.getId().toString());
                                
                                firebaseNotificationService.sendFcm(
                                    lender.getId(),
                                        "Buyer cancelled setup",
                                        merchantBusinessName + " cancelled future payment of ₹" + loan.getLoanAmount() + " in UPI app.",
                                        "TransactionLog",
                                    params
                                );
                                log.info("Firebase notification sent to lender {}", lender.getId());
                            } catch (Exception fcmEx) {
                                log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                            }
                        } else {
                            log.warn("Lender phone number is empty for cancelled loan: {}", loan.getId());
                        }
                    } catch (Exception smsEx) {
                        log.error("Error sending mandate cancelled SMS for loan: {}", loan.getId(), smsEx);
                    }

                }

                List<RepaymentAttempts> repaymentAttempts = repaymentAttemptsRepository.findByLoanId(loan.getId());

                for(RepaymentAttempts repaymentAttempt : repaymentAttempts) {
                    if(!repaymentAttempt.getStatus().equals(RepaymentStatus.PAID.name())
                            && !repaymentAttempt.getStatus().equals(RepaymentStatus.SETTLED.name())
                            && !repaymentAttempt.getStatus().equals(RepaymentStatus.EXPIRED.name())) {
                        repaymentAttempt.setStatus(RepaymentStatus.CANCELLED.name());
                        repaymentAttemptsRepository.save(repaymentAttempt);
                    }
                }

                BigDecimal rewards = BigDecimal.ZERO;
                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

                for (RepaymentSchedule schedule : repaymentSchedules) {
                    if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())
                            && !schedule.getStatus().equals(RepaymentStatus.SETTLED.name())
                            && !schedule.getStatus().equals(RepaymentStatus.EXPIRED.name())) {
                        schedule.setStatus(RepaymentStatus.CANCELLED.name());
                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);

                        rewards = rewards.add(schedule.getDiscount());
                    }
                }

                if(loan.getSocietyFlatId() != null) {
                    log.info("Removing society tenantId : {} , in society flatId : {} ", loan.getBorrowerId(), loan.getSocietyFlatId());
                    societyService.removeSocietyFlatTenant(loan.getSocietyFlatId());

                    Optional<SocietyDetails> societyDetailsOptional = societyDetailsRepository.findByAdminId(loan.getLenderId());
                    if(societyDetailsOptional.isPresent()) {
                        SocietyDetails societyDetails = societyDetailsOptional.get();
                        int onboardedUsers = societyDetails.getOnboardedUsers();
                        onboardedUsers--;
                        societyDetails.setOnboardedUsers(onboardedUsers);

                        BigDecimal usedBudget = societyDetails.getUsedBudget();
                        usedBudget = usedBudget.subtract(rewards);
                        societyDetails.setUsedBudget(usedBudget);

                        societyDetailsRepository.save(societyDetails);
                    }
                }

            } else if(currentStatus.equals("PAUSED")) {

                if (!loan.getStatus().equals(LoanStatus.PAID.name())
                        && !loan.getStatus().equals(LoanStatus.SETTLED.name())) {
                    loan.setStatus(LoanStatus.PAUSED.name());
                    //loan.setDueDate(LocalDate.now()); // not updating here, will let predebit scheduler handle PAUSED case
                    loan = loanService.saveLoansObj(loan);
                    loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

                    List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

                    for (RepaymentSchedule schedule : repaymentSchedules) {
                        if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())) {
                            schedule.setStatus(RepaymentStatus.PAUSED.name());

                            // setting today's schedule to last as paused schedule will never be picked if date is not set
                            if(schedule.getUpdatedDateExpected().equals(today)) {
                                int counter = 1;
                                LocalDate nextPaymentDate1 = null;
                                LocalDate paymentDate1 = schedule.getUpdatedDateExpected();
                                while(true) {
                                    nextPaymentDate1 = paymentDate1.plusDays(counter);
                                    Pageable pageable1 = PageRequest.of(0, 1);
                                    Page<RepaymentSchedule> repaymentSchedules1 = repaymentScheduleService.findByDateAndLoanId(nextPaymentDate1, loan.getId(), pageable1);
                                    if(CollectionUtils.isEmpty(repaymentSchedules1.getContent())) {
                                        break;
                                    }
                                    counter++;
                                }

                                schedule.setUpdatedDateExpected(nextPaymentDate1);

                            }

                            repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                        }
                    }


                    List<RepaymentAttempts> repaymentAttempts = repaymentAttemptsRepository.findByLoanId(loan.getId());

                    for(RepaymentAttempts repaymentAttempt : repaymentAttempts) {
                        if(!repaymentAttempt.getStatus().equals(RepaymentStatus.PAID.name())) {
                            repaymentAttempt.setStatus(RepaymentStatus.PAUSED.name());
                            repaymentAttemptsRepository.save(repaymentAttempt);
                        }
                    }

                    // Send mandate paused SMS to supplier (lender)
                    try {
                        if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                            // Build borrower name: firstName + lastName, fallback to borrowerBusinessName
                            String borrowerOwnerName = "";
                            if (StringUtils.isNotEmpty(borrower.getFirstName())) {
                                borrowerOwnerName = borrower.getFirstName();
                                if (StringUtils.isNotEmpty(borrower.getLastName())) {
                                    borrowerOwnerName += " " + borrower.getLastName();
                                }
                            }
                            
                            // Fallback to loan borrowerBusinessName if name is empty
                            if (StringUtils.isEmpty(borrowerOwnerName.trim())) {
                                borrowerOwnerName = StringUtils.isNotEmpty(loan.getBorrowerBusinessName()) 
                                    ? loan.getBorrowerBusinessName() : "Customer";
                            }

                            boolean supplierSmsResult = smsService.mandatePausedSupplierSms(
                                lender.getPhoneNumber(),
                                borrowerOwnerName,
                                loan.getLoanAmount(),
                                null
                            );
                            
                            log.info("Mandate paused supplier SMS sent to lender {}: {}", 
                                lender.getPhoneNumber(), supplierSmsResult ? "SUCCESS" : "FAILED");
                            
                            // Send Firebase notification to lender
                            try {
                                Map<String, String> params = new HashMap<>();
                                params.put("transactionId", loan.getId().toString());
                                
                                firebaseNotificationService.sendFcm(
                                    lender.getId(),
                                    "Buyer paused payment",
                                    borrowerOwnerName + " paused future payment of ₹" + loan.getLoanAmount() + " in UPI app.",
                                    "TransactionLog",
                                    params
                                );
                                log.info("Firebase notification sent to lender {}", lender.getId());
                            } catch (Exception fcmEx) {
                                log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                            }
                        } else {
                            log.warn("Lender phone number is empty for paused loan: {}", loan.getId());
                        }
                    } catch (Exception smsEx) {
                        log.error("Error sending mandate paused SMS for loan: {}", loan.getId(), smsEx);
                    }

                }

            } else if(currentStatus.equals("EXPIRED")) {

                if (!loan.getStatus().equals(LoanStatus.PAID.name())
                        && !loan.getStatus().equals(LoanStatus.SETTLED.name())) {
                    loan.setStatus(LoanStatus.EXPIRED.name());
                    loan.setDueDate(null);
                    loan = loanService.saveLoansObj(loan);
                    loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

                    List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

                    for (RepaymentSchedule schedule : repaymentSchedules) {
                        if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())) {
                            schedule.setStatus(RepaymentStatus.EXPIRED.name());
                            repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                        }
                    }

                    List<RepaymentAttempts> repaymentAttempts = repaymentAttemptsRepository.findByLoanId(loan.getId());

                    for(RepaymentAttempts repaymentAttempt : repaymentAttempts) {
                        if(!repaymentAttempt.getStatus().equals(RepaymentStatus.PAID.name())) {
                            repaymentAttempt.setStatus(RepaymentStatus.EXPIRED.name());
                            repaymentAttemptsRepository.save(repaymentAttempt);
                        }
                    }

                }

            }

        } catch (Exception ex) {
            log.error("Error in updating subscription decentroReferenceId : {} , status : {} ", decentroReferenceId, currentStatus);
            log.error("Error in processing decentro subscription status update : ", ex);
        }
        log.info("decentroReferenceId id : {} , current Status : {} ", decentroReferenceId, currentStatus);
        return callbackTracker;
    }

    public DecentroTracker processDecentroPaymentUpdate(PresentationCallback request) throws ApplicationException {

        log.info("Process Payment New Notification Webhook service called ... {} ", request);

        String decentroReferenceId = request.getReferenceId();
        String decentroSequenceId = request.getNotificationSequenceId();
        String currentStatus = request.getPresentationStatus();

        String decentroMandateId = request.getDecentroMandateId();

        LocalDate todayDate = LocalDate.now();
        LocalDate yesterday = todayDate.minusDays(1);
        LocalDate tomorrow = todayDate.plusDays(1);

        MandateCallbackResponse response = MandateCallbackResponse.builder().response_code("CB_00001").build();

        DecentroTracker callbackTracker;

        try {
            Loans checkLoans = loanService.getLoansByDecentroMandateId(decentroMandateId).get();

            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            String jsonResponse;
            try {
                jsonResponse = objectMapper.writeValueAsString(request);
            } catch (Exception e) {
                throw new RuntimeException("Error converting request to JSON", e);
            }

            Pageable pageable_updated = PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "createdAt"));
            Page<RepaymentSchedule> repaymentSchedulesPage = repaymentScheduleService.findByDateAndLoanId(todayDate, checkLoans.getId(), pageable_updated);
                if (!CollectionUtils.isEmpty(repaymentSchedulesPage.getContent())) {
                    RepaymentSchedule rs = repaymentSchedulesPage.getContent().get(0);

                    List<RepaymentAttempts> optionalRepaymentAttempts = repaymentAttemptsRepository.findByRepaymentScheduleId(rs.getId());

                    if(CollectionUtils.isEmpty(optionalRepaymentAttempts)) {
                        RepaymentAttempts attempts = RepaymentAttempts.builder()
                                .loanId(checkLoans.getId())
                                .repaymentScheduleId(rs.getId())
                                .paymentId(null)
                                .repaymentDateAttempt(todayDate)
                                .scheduledOn(todayDate)
                                .status(RepaymentAttemptStatus.INITIATED.name())
                                .cfPaymentId(null)
                                .cfSubscriptionId(null)
                                .paymentType("CHARGE")
                                .amount(rs.getRepaymentAmountExpected())
                                .discount(rs.getDiscount())
                                .description(null)
                                .decentroReferenceId(decentroReferenceId)
                                .decentroPresentationId(decentroSequenceId)
                                .decentroPresentationTime(LocalDateTime.now()) // add current's date with current time to show the instant down payment .
                                .partner(PartnerEnum.DECENTRO.name())
                                .build();

                        if (currentStatus.equalsIgnoreCase("SUCCESS")) {
                            attempts.setStatus(RepaymentAttemptStatus.SUCCESS.name());

                            if(!repaymentSchedulesPage.getContent().isEmpty() && rs.getIsTokenPayment() != null && rs.getIsTokenPayment().equals(Boolean.TRUE)) {
                                initiateDecentroRefund(UUID.randomUUID().toString(), request.getDecentroTxnId(), "Token Amount Refund", rs.getRepaymentAmountExpected().doubleValue(), rs.getLoanId(), rs.getId());
                            }


                        } else if (currentStatus.equalsIgnoreCase("FAILED")) {
                            attempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                            attempts.setRemarks("First payment failed"); // to be updated from actual response

                            checkLoans.setStatus(LoanStatus.EXPIRED.name());
                            checkLoans = loansRepository.save(checkLoans);

                            // Update all RepaymentSchedules to EXPIRED status
                            List<RepaymentSchedule> allSchedules = repaymentScheduleService.getRepaymentsByLoanId(checkLoans.getId());
                            for (RepaymentSchedule schedule : allSchedules) {
                                if (!schedule.getStatus().equals(RepaymentStatus.PAID.name())
                                        && !schedule.getStatus().equals(RepaymentStatus.SETTLED.name())
                                        && !schedule.getStatus().equals(RepaymentStatus.EXPIRED.name())) {
                                    schedule.setStatus(RepaymentStatus.EXPIRED.name());
                                    repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                                }
                            }

                            // Update all RepaymentAttempts to EXPIRED status
                            List<RepaymentAttempts> allAttempts = repaymentAttemptsRepository.findByLoanId(checkLoans.getId());
                            for (RepaymentAttempts attempt : allAttempts) {
                                if (!attempt.getStatus().equals(RepaymentStatus.PAID.name())
                                        && !attempt.getStatus().equals(RepaymentStatus.SETTLED.name())
                                        && !attempt.getStatus().equals(RepaymentStatus.EXPIRED.name())) {
                                    attempt.setStatus(RepaymentStatus.EXPIRED.name());
                                    repaymentAttemptsRepository.save(attempt);
                                }
                            }


                            try {
                                if(checkLoans.getPartner().name().equals(PartnerEnum.CASHFREE.name()))
                                    subscriptionDetailsService.cancelCashFreeSubscription(checkLoans.getSubscriptionId());
                                if(checkLoans.getPartner().name().equals(PartnerEnum.DECENTRO.name()))
                                    subscriptionDetailsService.cancelDecentroSubscription(checkLoans.getDecentroMandateId(), checkLoans.getId());
                            } catch (ApplicationException ex) {
                                log.error("Error occurred during cancellation of subscription ", ex);
                            }


                            // Send mandate cancelled SMS notifications
                            try {
                                User borrower = userRepository.findById(checkLoans.getBorrowerId()).get();
                                User lender = userRepository.findById(checkLoans.getLenderId()).get();
                                String merchantBusinessName = StringUtils.isNotEmpty(checkLoans.getBorrowerBusinessName())
                                        ? checkLoans.getBorrowerBusinessName() : borrower.getFirstName();

                                // Send SMS to merchant (borrower)
                                if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                                    boolean merchantSmsResult = smsService.mandateCancelledByMerchantTpapMerchantSms(
                                            borrower.getPhoneNumber(),
                                            merchantBusinessName,
                                            checkLoans.getLoanAmount(),
                                            null
                                    );
                                    log.info("Mandate cancelled merchant SMS sent to borrower {}: {}",
                                            borrower.getPhoneNumber(), merchantSmsResult ? "SUCCESS" : "FAILED");

//                            Send Firebase notification to borrower  -- Not needed
//                            try {
//                                Map<String, String> params = new HashMap<>();
//                                params.put("transactionId", loan.getId().toString());
//
//                                firebaseNotificationService.sendFcm(
//                                    borrower.getId(),
//                                    "Buyer cancelled setup",
//                                    merchantBusinessName + " cancelled future payment of ₹" + loan.getLoanAmount() + " in UPI app.",
//                                    "TransactionLog",
//                                    params
//                                );
//                                log.info("Firebase notification sent to borrower {}", borrower.getId());
//                            } catch (Exception fcmEx) {
//                                log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
//                            }
                                } else {
                                    log.warn("Borrower phone number is empty for cancelled loan: {}", checkLoans.getId());
                                }

                                // Send SMS to supplier (lender)
                                if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                                    boolean supplierSmsResult = smsService.mandateCancelledByMerchantTpapSupplierSms(
                                            lender.getPhoneNumber(),
                                            merchantBusinessName,
                                            checkLoans.getLoanAmount(),
                                            null
                                    );
                                    log.info("Mandate cancelled supplier SMS sent to lender {}: {}",
                                            lender.getPhoneNumber(), supplierSmsResult ? "SUCCESS" : "FAILED");
                                    
                                    // Send Firebase notification to lender
                                    try {
                                        Map<String, String> params = new HashMap<>();
                                        params.put("transactionId", checkLoans.getId().toString());

                                        firebaseNotificationService.sendFcm(
                                                lender.getId(),
                                                "Buyer cancelled setup",
                                                merchantBusinessName + " cancelled future payment of ₹" + checkLoans.getLoanAmount() + " in UPI app.",
                                                "TransactionLog",
                                                params
                                        );
                                        log.info("Firebase notification sent to lender {}", lender.getId());
                                    } catch (Exception fcmEx) {
                                        log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                                    }
                                } else {
                                    log.warn("Lender phone number is empty for cancelled loan: {}", checkLoans.getId());
                                }
                            } catch (Exception smsEx) {
                                log.error("Error sending mandate cancelled SMS for loan: {}", checkLoans.getId(), smsEx);
                            }


                            callbackTracker = DecentroTracker.builder()
                                    .referenceId(decentroReferenceId)
                                    .loanId(checkLoans.getId())
                                    .repaymentScheduleId(rs.getId())
                                    .decentroAction(DecentroActionEnum.PRESENTATION_CALLBACK.name())
                                    .status(currentStatus)
                                    .data(jsonResponse)
                                    .build();

                            return decentroTrackerRepository.save(callbackTracker);

                        }

                        repaymentAttemptsRepository.save(attempts);

                        rs.setDecentroReferenceId(decentroReferenceId);
                        rs.setDecentroPresentationId(decentroSequenceId);

                        repaymentScheduleService.saveRepaymentScheduleObj(rs);
                    }
                }


            String paymentMessage = StringUtils.isNotEmpty(request.getPresentationStatusDescription())
                    ? request.getPresentationStatusDescription() : "";

            Optional<RepaymentAttempts> repaymentAttemptsOptional = repaymentAttemptsRepository.findByDecentroReferenceId(decentroReferenceId);
            RepaymentAttempts repaymentAttempts = null;

            if(repaymentAttemptsOptional.isEmpty())
                throw new ApplicationException("Repayment Attempt for reference id not found : " + decentroReferenceId);
            repaymentAttempts = repaymentAttemptsOptional.get();

            Optional<RepaymentSchedule> optionalRepaymentSchedule = repaymentScheduleService.findById(repaymentAttempts.getRepaymentScheduleId());

            if(optionalRepaymentSchedule.isEmpty())
                throw new ApplicationException("Repayment Schedule Not Found.");

            RepaymentSchedule repaymentSchedule = optionalRepaymentSchedule.get();

            Optional<Loans> optionalLoans = loanService.getLoansById(repaymentSchedule.getLoanId());

            if(optionalLoans.isEmpty())
                throw new ApplicationException("Loan Not Found.");

            Loans loans = optionalLoans.get();

            Optional<User> optionalBorrower = userRepository.findById(loans.getBorrowerId());
            Optional<User> optionalLender = userRepository.findById(loans.getLenderId());

            if(optionalBorrower.isEmpty())
                throw new ApplicationException("Borrower User Not Found.");

            if(optionalLender.isEmpty())
                throw new ApplicationException("Lender User Not Found.");

            User borrower = optionalBorrower.get();
            User lender = optionalLender.get();

            String borrowerName = borrower.getFirstName();

            if(StringUtils.isNotEmpty(borrower.getLastName()))
                borrowerName = borrowerName + " " + borrower.getLastName();


            // logic to check duplicate decentro message

            Optional<DecentroTracker> tracker = decentroTrackerRepository.findByDecentroActionAndReferenceIdAndStatus(
                    DecentroActionEnum.PRESENTATION_CALLBACK.name(),
                    decentroReferenceId,
                    currentStatus
            );

            if (tracker.isPresent()) {
                log.info("Processing duplicate presentation message : {} ", tracker.get().getId());
                return tracker.get();
            }

            callbackTracker = DecentroTracker.builder()
                    .referenceId(decentroReferenceId)
                    .loanId(loans.getId())
                    .repaymentScheduleId(repaymentSchedule.getId())
                    .decentroAction(DecentroActionEnum.PRESENTATION_CALLBACK.name())
                    .status(currentStatus)
                    .data(jsonResponse)
                    .build();


            decentroTrackerRepository.save(callbackTracker);

            log.info("processDecentroPaymentUpdate borrower phone : {}, paymentStatus : {} ", borrower.getPhoneNumber(), currentStatus);

            log.info("Processing repayment for loan: {} and schedule : {} ", loans.getId(), repaymentSchedule.getId());

            if(currentStatus.equalsIgnoreCase("SUCCESS")) {

                log.info("processPaymentNotification CHARGE Status received SUCCESS ");

                if(loans.getStatus().equals(LoanStatus.PAID.name()) && loans.getIsCashClosure() == Boolean.TRUE) {
                    // loan pre cash closure
                }

                repaymentSchedule.setStatus(RepaymentStatus.PAID.name());
                repaymentSchedule.setRepaymentAmountPaid(repaymentSchedule.getRepaymentAmountExpected());
                repaymentSchedule.setRepaymentDatePaid(todayDate);

                repaymentSchedule.setReceiveBankReferenceNumber(request.getBankReferenceNumber());
                repaymentSchedule.setReceiveNpciTransactionId(request.getNpciTxnId());
                repaymentSchedule.setReceiveConsumerUrn(request.getConsumerUrn());

                repaymentSchedule = repaymentScheduleService.saveRepaymentScheduleObj(repaymentSchedule);


                // Fetch the nearest ACTIVE repayment schedule
                Optional<RepaymentSchedule> nearestSchedule = repaymentScheduleService.findNearestActiveSchedule(loans.getId());
                LocalDate dueDate = nearestSchedule.map(RepaymentSchedule::getUpdatedDateExpected).orElse(null);
                loans.setDueDate(dueDate);
                loanService.saveLoansObj(loans);

                if(loans.getSocietyFlatId() != null && StringUtils.isNotEmpty(lender.getEmail())) {

                    SocietyFlats societyFlats = societyFlatsRepository.findById(loans.getSocietyFlatId()).get();
                    String emailSubject = "Payment Initiated by Flat " + societyFlats.getFlatNumber();

                    Map<String, Object> templateModel = new HashMap<>();
                    templateModel.put("societyName", lender.getBusinessName());
                    templateModel.put("residentName", borrowerName);
                    templateModel.put("flatNo", societyFlats.getFlatNumber());
                    templateModel.put("amount", repaymentSchedule.getRepaymentAmountPaid());
                    templateModel.put("date", repaymentSchedule.getRepaymentDatePaid());
                    templateModel.put("dashboardLink", "https://business.circlepay.in/");

                    try {
                        emailService.sendEmailWithTemplate(
                                lender.getEmail(),
                                emailSubject,
                                "payment-received",
                                templateModel,
                                null,
                                null
                        );
                    } catch (ApplicationException ex) {
                        log.error("Error in sending payment received e-mail ", ex);
                    }
                }


                if(repaymentAttempts != null) {
                    repaymentAttempts.setStatus(RepaymentAttemptStatus.SUCCESS.name());
                    repaymentAttemptsRepository.save(repaymentAttempts);
                }

                log.info("processPaymentNotification Payment Schedule status set to PAID, ID : {}", repaymentSchedule.getId());

                boolean isLoanPaid = true;
                boolean isLoanFailed = false;

                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loans.getId());

                for(RepaymentSchedule obj : repaymentSchedules) {
                    if(!obj.getStatus().equals(LoanStatus.PAID.name())) {
                        isLoanPaid = false;
                        break;
                    }
                }
                for(RepaymentSchedule obj : repaymentSchedules) {
                    if (obj.getStatus().equals(LoanStatus.FAILED.name())) {
                        isLoanFailed = true;
                        break;
                    }
                }

                // all repayments should be paid and loan should not be of type subscription/prepaid
                if (isLoanPaid && loans.getIsPostPaid().equals(Boolean.TRUE)) {
                    loans.setStatus(LoanStatus.PAID.name());
                    loans.setDueDate(LocalDate.now());
                    loans.setFinalPaymentDate(todayDate);
                    loanService.saveLoansObj(loans);
                    loansStagesService.createLoanStage(loans.getId(), loans.getStatus());

                    // update USER BONUS to set the status as ACTIVE
                    userBonusService.updateUserBonusStatusByLoanId(loans.getId(), BonusStatus.ACTIVE);

                    // check if onboarding bonus exists, if yes then take action
                    userBonusService.updateOnboardingBonusStatus(loans.getBorrowerId());

                    // Send SMS notifications for payment completion
                    try {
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
                                params.put("transactionId", loans.getId().toString());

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
                                params.put("transactionId", loans.getId().toString());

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
                    } catch (Exception smsEx) {
                        log.error("Error sending payment notification SMS for loan: {}", loans.getId(), smsEx);
                    }

                    /*
                    Cancel decentro mandate to integrate once api is available
                     */
//                    try {
//                        cancelSubscription(loans.getSubscriptionId());
//                    } catch (Exception ex) {
//                        log.error("Error occurred during cancellation of subscription ", ex);
//                    }

                    try {
                        if(loans.getPartner().name().equals(PartnerEnum.CASHFREE.name()))
                            subscriptionDetailsService.cancelCashFreeSubscription(loans.getSubscriptionId());
                        if(loans.getPartner().name().equals(PartnerEnum.DECENTRO.name()))
                            subscriptionDetailsService.cancelDecentroSubscription(loans.getDecentroMandateId(), loans.getId());
                    } catch (ApplicationException ex) {
                        log.error("Error occurred during cancellation of subscription ", ex);
                    }

                }

                if(StringUtils.isNotEmpty(borrower.getEmail()) && 1==2) {
                    try {
                        // Get lender owner if exists, otherwise use lender
                        User lenderOwner = lender;
                        if (lender.getOwnerId() != null) {
                            Optional<User> lenderOwnerOpt = userRepository.findById(lender.getOwnerId());
                            if (lenderOwnerOpt.isPresent()) {
                                lenderOwner = lenderOwnerOpt.get();
                            }
                        }

                        String lenderOwnerBusinessName = StringUtils.isNotEmpty(lenderOwner.getBusinessName())
                            ? lenderOwner.getBusinessName()
                            : (StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "Distributor");

                        String borrowerBusinessName = StringUtils.isNotEmpty(borrower.getBusinessName())
                            ? borrower.getBusinessName()
                            : borrowerName;

                        // Format receipt code as CP + date + repayment schedule ID
                        LocalDate paymentDate = repaymentSchedule.getRepaymentDatePaid();
                        String receiptCode = String.format("CP%s%05d",
                            paymentDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")),
                            loans.getId());

                        // Format payment date
                        String formattedPaymentDate = paymentDate.format(
                            java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy", java.util.Locale.ENGLISH));

                        // Calculate total amount by summing repaymentAmountExpected of all repayment schedules
                        // Exclude repayment schedules where isTokenPayment is not null and is true
                        // Also exclude repayment schedules where remarks is not null and is PAID_BY_CASH
                        List<RepaymentSchedule> allRepaymentSchedules = repaymentScheduleRepository.findByLoanId(loans.getId());
                        BigDecimal totalAmount = allRepaymentSchedules.stream()
                            .filter(rs -> rs.getIsTokenPayment() == null || !rs.getIsTokenPayment())
                            .filter(rs -> rs.getRemarks() == null || !"PAID_BY_CASH".equals(rs.getRemarks()))
                            .map(RepaymentSchedule::getRepaymentAmountExpected)
                            .filter(amount -> amount != null)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                        // Format amount
                        String formattedAmount = String.format("%.2f", totalAmount);

                        // Invoice reference - use loan ID
                        String invoiceReference = "";

                        if(StringUtils.isNotEmpty(loans.getLenderRemarks()))
                            invoiceReference = loans.getLenderRemarks();

                        // Payment method - UPI by default for Decentro
                        String merchantUpiCode = StringUtils.isNotEmpty(loans.getBorrowerUpi())
                            ? loans.getBorrowerUpi() : "UPI";

                        // Prepare email template data
                        Map<String, Object> templateModel = new HashMap<>();
                        templateModel.put("receiptCode", receiptCode);
                        templateModel.put("amount", formattedAmount);
                        templateModel.put("lenderOwnerBusinessName", lenderOwnerBusinessName);
                        templateModel.put("paymentDate", formattedPaymentDate);
                        templateModel.put("merchantUpiCode", "UPI (" + merchantUpiCode + ")");
                        templateModel.put("invoiceReference", invoiceReference);
                        templateModel.put("borrowerBusinessName", borrowerBusinessName);

                        // Send payment receipt email with PDF attachment
                        String subject = "Payment Receipt - " + receiptCode;

                        // Add 2 random emails as BCC
                        String[] bccEmails = {"ops@example.com", "admin@example.com"};

                        // Generate PDF filename
                        String pdfFileName = "Payment-Receipt-" + receiptCode + ".pdf";

                        emailService.sendEmailWithTemplateAndPdfAttachment(
                                borrower.getEmail().trim(),
                                subject,
                                "merchant-payment-paid-template-new",  // Email body template (new design)
                                "merchant-payment-paid-pdf-attachment",  // PDF attachment template (old design)
                                templateModel,  // Template model for email body
                                templateModel,  // Template model for PDF attachment (same data)
                                pdfFileName,
                                bccEmails
                        );

                        log.info("Payment receipt email with PDF attachment sent to borrower {} at email: {}", borrower.getId(), borrower.getEmail());
                    } catch (Exception emailEx) {
                        log.error("Error sending payment receipt email to borrower {}: {}", borrower.getId(), emailEx.getMessage(), emailEx);
                    }
                }

                if(isLoanFailed) {
                    loans.setStatus(LoanStatus.FAILED.name());
                    loanService.saveLoansObj(loans);
                    loansStagesService.createLoanStage(loans.getId(), loans.getStatus());
                }

            }

            /*
            To check based on data...
             */
            else if(currentStatus.equalsIgnoreCase("FAILED")) {

                if(loans.getStatus().equals(LoanStatus.PAID.name())
                        || loans.getStatus().equals(LoanStatus.SETTLED.name())
                        || loans.getStatus().equals(LoanStatus.CANCELLED.name())) {

                    if(repaymentAttempts != null) {
                        repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                        repaymentAttempts.setDescription("Transaction is been marked " + loans.getStatus() + " by merchant");
                        repaymentAttemptsRepository.save(repaymentAttempts);
                    }
                    log.info("Skipping failed repayment as loan status is {} : ", loans.getStatus());
                    return callbackTracker;
                }

                LocalDate paymentDate = repaymentSchedule.getUpdatedDateExpected();
                int counter = 1;
                LocalDate nextPaymentDate = null;
                while(true) {
                    nextPaymentDate = paymentDate.plusDays(counter);
                    Pageable pageable = PageRequest.of(0, 1);
                    Page<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.findByDateAndLoanId(nextPaymentDate, loans.getId(), pageable);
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

                // Send SMS notifications based on retry count
                try {
                    int retryCount = repaymentSchedule.getRetryCount() != null ? repaymentSchedule.getRetryCount() : 0;
                    
                    if (retryCount == 0) {
                        // First time failure - send first time SMS
                        sendFirstTimeFailureSms(loans, borrower, lender, repaymentSchedule);
                    } else if (retryCount == 1) {
                        // Second time failure - send second time SMS
                        sendSecondTimeFailureSms(loans, borrower, lender, repaymentSchedule);
                    }
                } catch (Exception smsEx) {
                    log.error("Error sending payment failure SMS for loan: {}", loans.getId(), smsEx);
                }

                if(repaymentAttempts != null) {
                    repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                    repaymentAttemptsRepository.save(repaymentAttempts);
                }

                loans.setStatus(LoanStatus.FAILED.name());
                loanService.saveLoansObj(loans);
                loansStagesService.createLoanStage(loans.getId(), loans.getStatus());

                // Fetch the nearest ACTIVE repayment schedule
                Optional<RepaymentSchedule> nearestSchedule = repaymentScheduleService.findNearestActiveSchedule(loans.getId());
                LocalDate dueDate = nearestSchedule.map(RepaymentSchedule::getUpdatedDateExpected).orElse(null);
                loans.setDueDate(dueDate);
                loanService.saveLoansObj(loans);

            }

        } catch (Exception ex) {
            log.error("Error in updating payment decentroReferenceId : {} , status : {} ", decentroReferenceId, currentStatus);
            log.error("Error in processing decentro subscription status update : ", ex);
            throw new ApplicationException("Error occurred during payment webhook notification");
        }

        return callbackTracker;

    }

    /**
     * Sends first time payment failure SMS notifications to both merchant and supplier
     */
    private void sendFirstTimeFailureSms(Loans loan, User borrower, User lender, RepaymentSchedule repaymentSchedule) {
        // Send SMS to merchant (borrower)
        try {
            if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                String supplierBusinessName = getLenderBusinessName(lender);
                
                boolean merchantSmsResult = smsService.paymentFailedFirstTimeMerchantSms(
                    borrower.getPhoneNumber(),
                    repaymentSchedule.getRepaymentAmountExpected(),
                    supplierBusinessName,
                    null
                );
                
                log.info("First time payment failure merchant SMS sent to borrower {}: {}", 
                    borrower.getPhoneNumber(), merchantSmsResult ? "SUCCESS" : "FAILED");
                
                // Send Firebase notification to borrower
                try {
                    Map<String, String> params = new HashMap<>();
                    params.put("transactionId", loan.getId().toString());
                    
                    firebaseNotificationService.sendFcm(
                        borrower.getId(),
                        "Payment failed (retrying)",
                        "₹" + repaymentSchedule.getRepaymentAmountExpected() + " to " + supplierBusinessName + " failed (1st try). Auto retry scheduled—ensure balance.",
                        "TransactionLog",
                        params
                    );
                    log.info("Firebase notification sent to borrower {}", borrower.getId());
                } catch (Exception fcmEx) {
                    log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
                }
            } else {
                log.warn("Borrower phone number is empty for loan: {}", loan.getId());
            }
        } catch (Exception ex) {
            log.error("Error sending first time payment failure merchant SMS for loan: {}", loan.getId(), ex);
        }

        // Send SMS to supplier (lender) - using lender's direct phone number
        try {
            if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {

                String borrowerBusinessName = "";
                if(StringUtils.isNotEmpty(loan.getBorrowerBusinessName()))
                    borrowerBusinessName = loan.getBorrowerBusinessName();

                if(StringUtils.isEmpty(borrowerBusinessName))
                    borrowerBusinessName = StringUtils.isNotEmpty(borrower.getBusinessName())
                            ? borrower.getBusinessName() : borrower.getFirstName();
                
                boolean supplierSmsResult = smsService.paymentFailedFirstTimeSupplierSms(
                    lender.getPhoneNumber(),
                    repaymentSchedule.getRepaymentAmountExpected(),
                    borrowerBusinessName,
                    null
                );
                
                log.info("First time payment failure supplier SMS sent to lender {}: {}", 
                    lender.getPhoneNumber(), supplierSmsResult ? "SUCCESS" : "FAILED");
                
                // Send Firebase notification to lender
                try {
                    Map<String, String> params = new HashMap<>();
                    params.put("transactionId", loan.getId().toString());
                    
                    firebaseNotificationService.sendFcm(
                        lender.getId(),
                        "Payment failed (1st try)",
                        "₹" + repaymentSchedule.getRepaymentAmountExpected() + " from " + borrowerBusinessName + " failed. Auto retry scheduled.",
                        "TransactionLog",
                        params
                    );
                    log.info("Firebase notification sent to lender {}", lender.getId());
                } catch (Exception fcmEx) {
                    log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                }
            } else {
                log.warn("Lender phone number is empty for loan: {}", loan.getId());
            }
        } catch (Exception ex) {
            log.error("Error sending first time payment failure supplier SMS for loan: {}", loan.getId(), ex);
        }
    }

    /**
     * Sends second time payment failure SMS notifications to both merchant and supplier
     */
    private void sendSecondTimeFailureSms(Loans loan, User borrower, User lender, RepaymentSchedule repaymentSchedule) {
        // Send SMS to merchant (borrower)
        try {
            if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                String lenderBusinessName = getLenderBusinessName(lender);
                
                boolean merchantSmsResult = smsService.paymentFailedSecondTimeMerchantSms(
                    borrower.getPhoneNumber(),
                    repaymentSchedule.getRepaymentAmountExpected(),
                    lenderBusinessName,
                    null
                );
                
                log.info("Second time payment failure merchant SMS sent to borrower {}: {}", 
                    borrower.getPhoneNumber(), merchantSmsResult ? "SUCCESS" : "FAILED");
                
                // Send Firebase notification to borrower
                try {
                    Map<String, String> params = new HashMap<>();
                    params.put("transactionId", loan.getId().toString());
                    
                    firebaseNotificationService.sendFcm(
                        borrower.getId(),
                        "Payment failed",
                        "₹" + repaymentSchedule.getRepaymentAmountExpected() + " to " + lenderBusinessName + " failed (2nd try). Contact supplier to complete payment.",
                        "TransactionLog",
                        params
                    );
                    log.info("Firebase notification sent to borrower {}", borrower.getId());
                } catch (Exception fcmEx) {
                    log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
                }
            } else {
                log.warn("Borrower phone number is empty for loan: {}", loan.getId());
            }
        } catch (Exception ex) {
            log.error("Error sending second time payment failure merchant SMS for loan: {}", loan.getId(), ex);
        }

        // Send SMS to supplier (lender) - using lender's direct phone number
        try {
            if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                String borrowerBusinessName = "";
                if(StringUtils.isNotEmpty(loan.getBorrowerBusinessName()))
                    borrowerBusinessName = loan.getBorrowerBusinessName();

                if(StringUtils.isEmpty(borrowerBusinessName))
                    borrowerBusinessName = StringUtils.isNotEmpty(borrower.getBusinessName())
                            ? borrower.getBusinessName() : borrower.getFirstName();
                
                boolean supplierSmsResult = smsService.paymentFailedSecondTimeSupplierSms(
                    lender.getPhoneNumber(),
                    repaymentSchedule.getRepaymentAmountExpected(),
                    borrowerBusinessName,
                    null
                );
                
                log.info("Second time payment failure supplier SMS sent to lender {}: {}", 
                    lender.getPhoneNumber(), supplierSmsResult ? "SUCCESS" : "FAILED");
                
                // Send Firebase notification to lender
                try {
                    Map<String, String> params = new HashMap<>();
                    params.put("transactionId", loan.getId().toString());
                    
                    firebaseNotificationService.sendFcm(
                        lender.getId(),
                        "Retry needed",
                        "₹" + repaymentSchedule.getRepaymentAmountExpected() + " from " + borrowerBusinessName + " failed again (2nd try). Please retry in CirclePay.",
                        "TransactionLog",
                        params
                    );
                    log.info("Firebase notification sent to lender {}", lender.getId());
                } catch (Exception fcmEx) {
                    log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                }
            } else {
                log.warn("Lender phone number is empty for loan: {}", loan.getId());
            }
        } catch (Exception ex) {
            log.error("Error sending second time payment failure supplier SMS for loan: {}", loan.getId(), ex);
        }
    }

    /**
     * Gets the appropriate business name for lender, checking owner hierarchy
     */
    private String getLenderBusinessName(User lender) {
        // Check if lender has an owner
        if (lender.getOwnerId() != null) {
            try {
                User lenderOwner = userRepository.findById(lender.getOwnerId()).orElse(null);
                if (lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getBusinessName())) {
                    // Use lender owner's business name if available
                    return lenderOwner.getBusinessName();
                }
            } catch (Exception ex) {
                log.warn("Error fetching lender owner for lender ID: {}", lender.getId(), ex);
            }
        }

        // Fallback to lender's own business name or first name
        return StringUtils.isNotEmpty(lender.getBusinessName())
            ? lender.getBusinessName() : lender.getFirstName();
    }

    /**
     * Initiates a refund for a UPI payment through Decentro
     *
     * @param referenceId Unique reference ID for this refund request
     * @param originalTransactionId The original Decentro transaction ID to refund
     * @param purposeMessage Purpose/reason for the refund
     * @param amount Amount to refund
     * @param loanId Optional loan ID for tracking purposes
     * @param repaymentScheduleId Optional repayment schedule ID for tracking purposes
     * @return DecentroRefundResponse containing refund details
     * @throws ApplicationException if refund fails
     */
    public DecentroRefundResponse initiateDecentroRefund(
            String referenceId,
            String originalTransactionId,
            String purposeMessage,
            double amount,
            Long loanId,
            Long repaymentScheduleId) throws ApplicationException {

        log.info("Initiating Decentro refund - Reference ID: {}, Original Transaction ID: {}, Amount: {}",
                referenceId, originalTransactionId, amount);

        try {
            // Build request object
            DecentroRefundRequest request = DecentroRefundRequest.builder()
                    .referenceId(referenceId)
                    .originalTransactionId(originalTransactionId)
                    .purposeMessage(purposeMessage)
                    .amount(amount)
                    .build();

            // Create ObjectMapper for JSON conversion
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());

            // Convert request to JSON
            String jsonRequest;
            try {
                jsonRequest = objectMapper.writeValueAsString(request);
            } catch (Exception e) {
                throw new RuntimeException("Error converting refund request to JSON", e);
            }

            log.info("Decentro refund request JSON: {}", jsonRequest);

            // Create request tracker entry
            DecentroTracker requestTracker = DecentroTracker.builder()
                    .referenceId(referenceId)
                    .loanId(loanId)
                    .repaymentScheduleId(repaymentScheduleId)
                    .decentroAction(DecentroActionEnum.REFUND_REQUEST.name())
                    .data(jsonRequest)
                    .build();
            decentroTrackerRepository.save(requestTracker);

            log.info("Decentro refund request tracker saved with ID: {}", requestTracker.getId());

            // Set HTTP headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(java.util.Collections.singletonList(MediaType.APPLICATION_JSON));
            headers.set("client_id", decentroRequestId);
            headers.set("client_secret", decentroRequestSecretKey);

            // Create HTTP entity
            HttpEntity<String> requestEntity = new HttpEntity<>(jsonRequest, headers);

            // Make the API call
            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<DecentroRefundResponse> response = restTemplate.exchange(
                    decentroRefundUrl,
                    HttpMethod.POST,
                    requestEntity,
                    DecentroRefundResponse.class
            );

            log.info("Decentro refund API response code: {}", response.getStatusCode().value());
            log.info("Decentro refund API response body: {}", response.getBody());

            // Convert response to JSON for tracking
            String jsonResponse;
            try {
                jsonResponse = objectMapper.writeValueAsString(response.getBody());
            } catch (Exception e) {
                throw new RuntimeException("Error converting refund response to JSON", e);
            }

            // Create response tracker entry
            DecentroTracker responseTracker = DecentroTracker.builder()
                    .referenceId(referenceId)
                    .loanId(loanId)
                    .repaymentScheduleId(repaymentScheduleId)
                    .decentroTransactionId(response.getBody() != null ? response.getBody().getDecentroTxnId() : null)
                    .decentroAction(DecentroActionEnum.REFUND_RESPONSE.name())
                    .status(response.getBody() != null ? response.getBody().getApiStatus() : null)
                    .data(jsonResponse)
                    .build();
            decentroTrackerRepository.save(responseTracker);

            log.info("Decentro refund response tracker saved with ID: {}", responseTracker.getId());

            // Check if refund was successful
            if (response.getStatusCode().value() == 200 && response.getBody() != null) {
                log.info("Decentro refund initiated successfully - Decentro Txn ID: {}, Status: {}",
                        response.getBody().getDecentroTxnId(),
                        response.getBody().getData() != null ? response.getBody().getData().getRefundStatus() : "UNKNOWN");
                return response.getBody();
            } else {
                throw new ApplicationException(
                        "Decentro refund failed - Response code: " + response.getStatusCode().value(),
                        HttpStatus.INTERNAL_SERVER_ERROR
                );
            }

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error initiating Decentro refund for reference ID: {} - {}", referenceId, e.getMessage(), e);
            throw new ApplicationException(
                    "Failed to initiate Decentro refund: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

}
