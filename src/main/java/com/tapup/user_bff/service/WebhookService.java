package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tapup.user_bff.app_enum.*;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CancelSubscriptionRequest;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CancelSubscriptionResponse;
import com.tapup.user_bff.dto.cashfree.webhook.SubscriptionWebhookDto;
import com.tapup.user_bff.dto.cashfree.webhook.WebhookResponse;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.model.mongo.CashFreeWebhook;
import com.tapup.user_bff.repository.InstallmentDiscountRepository;
import com.tapup.user_bff.repository.RepaymentAttemptsRepository;
import com.tapup.user_bff.repository.SocietyDetailsRepository;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.utils.DateUtils;
import com.tapup.user_bff.utils.DiscountUtils;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.MultiValueMap;

import javax.swing.text.html.Option;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.tapup.user_bff.constants.ApplicationConstant.CHARGE_LIMIT;
import static com.tapup.user_bff.constants.ApplicationConstant.SOCIETY_CATEGORY;

@Slf4j
@Service
public class WebhookService {

    private final LineOfCreditService lineOfCreditService;
    private final LoanService loanService;
    private final RepaymentScheduleService repaymentScheduleService;
    private final UserRepository userRepository;
    private final RepaymentAttemptsRepository repaymentAttemptsRepository;
    private final LoansStagesService loansStagesService;
    private final InstallmentDiscountRepository installmentDiscountRepository;

    private final HttpService httpService;

    private final DateUtils dateUtils;
    private final DiscountUtils discountUtils;

    private final SocietyService societyService;
    private final SocietyDetailsRepository societyDetailsRepository;
    private final SmsService smsService;
    private final FirebaseNotificationService firebaseNotificationService;

    @Value("${cashfree.client.id}")
    private String cashFreeClientId;

    @Value("${cashfree.client.secret}")
    private String cashFreeClientSecret;

    @Value("${cashfree.cancelsubscription.new.url}")
    private String cancelSubscriptionUrl;

    public WebhookService(LineOfCreditService lineOfCreditService,
                          LoanService loanService,
                          RepaymentScheduleService repaymentScheduleService,
                          UserRepository userRepository,
                          RepaymentAttemptsRepository repaymentAttemptsRepository,
                          LoansStagesService loansStagesService,
                          HttpService httpService,
                          DateUtils dateUtils,
                          InstallmentDiscountRepository installmentDiscountRepository,
                          DiscountUtils discountUtils,
                          SocietyService societyService,
                          SocietyDetailsRepository societyDetailsRepository,
                          SmsService smsService,
                          FirebaseNotificationService firebaseNotificationService) {
        this.lineOfCreditService = lineOfCreditService;
        this.loanService = loanService;
        this.repaymentScheduleService = repaymentScheduleService;
        this.userRepository = userRepository;
        this.repaymentAttemptsRepository = repaymentAttemptsRepository;
        this.loansStagesService = loansStagesService;
        this.httpService = httpService;
        this.dateUtils = dateUtils;
        this.installmentDiscountRepository = installmentDiscountRepository;
        this.discountUtils = discountUtils;
        this.societyService = societyService;
        this.societyDetailsRepository = societyDetailsRepository;
        this.smsService = smsService;
        this.firebaseNotificationService = firebaseNotificationService;
    }


//    public void processPaymentNotification(SubscriptionWebhookDto request) throws ApplicationException {
//
//        log.info("Process Payment Notification Webhook service called ... ");
//
//        try {
//            CashFreeWebhook webhook = CashFreeWebhook.builder()
//                    .data(request.getData())
//                    .type(request.getType())
//                    .event_time(request.getEvent_time())
//                    .build();
//
//            cashFreeRepository.save(webhook);
//
//            log.info("processPaymentNotification Cashfree Webhook notification saved ... ");
//
//            String paymentRef = webhook.getData().getOrder().getOrder_id();
//            String[] refs =  paymentRef.split("_");
//
//            Integer subRefId = Integer.valueOf(refs[1]);
//            String type = refs[2];
//            String paymentStatus = webhook.getData().getPayment().getPayment_status();
//            Double paidAmount = Double.valueOf(webhook.getData().getPayment().getPayment_amount());
//            String remarks = webhook.getData().getPayment().getPayment_message();
//
//            log.info("processPaymentNotification subRefId : {}, type : {}, paymentStatus : {} ", subRefId, type, paymentStatus);
//
//            Optional<LineOfCredit> optionalLineOfCredit = lineOfCreditService.getLineOfCreditBySubRefId(subRefId);
//
//            if(optionalLineOfCredit.isEmpty())
//                throw new Exception("Error fetching Line of Credit with subRefId : " + subRefId);
//
//            LineOfCredit lineOfCredit = optionalLineOfCredit.get();
//
//            log.info("processPaymentNotification Line Of Credit fetched : {} ", lineOfCredit.getId());
//
//            Optional<Loans> loansOptional = loanService.getLoansByLocId(lineOfCredit.getId());
//
//            if(loansOptional.isEmpty())
//                throw new Exception("Error fetching Loan with LOC ID : " + lineOfCredit.getId());
//
//            Loans loans = loansOptional.get();
//
//            log.info("processPaymentNotification Loan details fetched : {} ", loans.getId());
//
//            if(type.equalsIgnoreCase("AUTH")) {
//                log.info("processPaymentNotification Payment Type received AUTH ");
//
//                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loans.getId());
//
//                if(paymentStatus.equalsIgnoreCase("SUCCESS")) {
//                    log.info("processPaymentNotification AUTH Status received SUCCESS ");
//
//                    for(RepaymentSchedule schedule : repaymentSchedules) {
//                        schedule.setStatus(RepaymentStatus.PENDING.name());
//                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);
//                    }
//
//                    lineOfCredit.setStatus(LineOfCreditStatus.ACTIVE.name());
//                    loans.setStatus(LoanStatus.PENDING.name());
//
//                } else if (paymentStatus.equalsIgnoreCase("FAILED")) {
//                    log.info("processPaymentNotification AUTH Status received FAILED ");
//
//                    loans.setStatus(LoanStatus.EXPIRED.name());
//                    lineOfCredit.setStatus(LineOfCreditStatus.EXPIRED.name());
//                }
//                loans = loanService.saveLoansObj(loans);
//                lineOfCredit = lineOfCreditService.saveLineOfCredit(lineOfCredit);
//
//                log.info("processPaymentNotification Loan status updated : {} ", loans.getStatus());
//            }
//
//            if(type.equalsIgnoreCase("CHARGE")) {
//
//                log.info("processPaymentNotification Payment type received CHARGE ");
//
//                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loans.getId());
//
//                if(CollectionUtils.isEmpty(repaymentSchedules))
//                    throw new Exception("Repayment Schedules not found for loan ID : " + loans.getId());
//
//                Collections.sort(repaymentSchedules);
//
//
//                if(paymentStatus.equalsIgnoreCase("SUCCESS")) {
//
//                    log.info("processPaymentNotification CHARGE Status received SUCCESS ");
//
//
//                    // if loan is already marked PAID via cash then we refund the amount to the user else we check the schedule
//                    // which is initiated and amount of payment match the schedule and we mark the schedule as paid
//
//                    if(loans.getStatus().equals(LoanStatus.PAID.name()) && loans.getIsCashClosure() == Boolean.TRUE) {
//
//
//
//                        // refund flow
//                    } else {
//
//                        for (RepaymentSchedule schedule : repaymentSchedules) {
//                            if (schedule.getStatus().equalsIgnoreCase(RepaymentStatus.INITIATED.name())
//                                    && schedule.getRepaymentAmountExpected().equals(paidAmount)) {
//                                schedule.setStatus(RepaymentStatus.PAID.name());
//                                LocalDate todayDate = LocalDate.now();
//                                schedule.setRepaymentAmountPaid(schedule.getRepaymentAmountExpected());
//                                schedule.setRepaymentDatePaid(todayDate);
//                                schedule = repaymentScheduleService.saveRepaymentScheduleObj(schedule);
//
//                                log.info("processPaymentNotification Payment Schedule status set to PAID, ID : {}", schedule.getId());
//
//                                break;
//                            }
//                        }
//
//                        boolean isLoanPaid = true;
//                        for(RepaymentSchedule schedule : repaymentSchedules) {
//                            if(!schedule.getStatus().equals(LoanStatus.PAID.name())) {
//                                isLoanPaid = false;
//                                break;
//                            }
//                        }
//
//                        // need to revisit the logic, should change it to checking the repayment schedules again
//                        if (isLoanPaid) {
//                            loans.setStatus(LoanStatus.PAID.name());
//                            loanService.saveLoansObj(loans);
//                        }
//                    }
//
//                } else if (paymentStatus.equalsIgnoreCase("FAILED")) {
//
//                    log.info("processPaymentNotification CHARGE Status received FAILED ");
//
//                    int i = 0;
//
//                    LocalDate date = LocalDate.now();
//
//                    LocalDate yesterday = date.minusDays(1);
//
//                    // if loan is already paid via cash then we don't care for failed payments and we ignore
//                    if(!loans.getStatus().equals(LoanStatus.PAID.name())) {
//
//                        for (RepaymentSchedule schedule : repaymentSchedules) {
//
////                        if((schedule.getStatus().equalsIgnoreCase(RepaymentStatus.INITIATED.name()))
////                                && (schedule.getUpdatedDateExpected().equals(yesterday))) {
//
//                            if (schedule.getStatus().equalsIgnoreCase(RepaymentStatus.INITIATED.name())
//                                    && schedule.getRepaymentAmountExpected().equals(paidAmount)) {
//
//                                schedule.setStatus(RepaymentStatus.FAILED.name());
//                                schedule.setRemarks(remarks);
//
//                                LocalDate nextPaymentDate = schedule.getUpdatedDateExpected().plusDays(1);
//                                schedule.setUpdatedDateExpected(nextPaymentDate);
//                                schedule.setRetryCount(schedule.getRetryCount() + 1);
//
////                            if(i < repaymentSchedules.size() - 1) {
////                                LocalDate nextRetryDate = repaymentSchedules.get(i+1).getUpdatedDateExpected();
////                                schedule.setUpdatedDateExpected(nextRetryDate);
////                            }
//
//                                repaymentScheduleService.saveRepaymentScheduleObj(schedule);
//
//                                log.info("processPaymentNotification Payment Schedule status set to FAILED, ID : {}", schedule.getId());
//
//                                i++;
//                                break;
//                            }
//                        }
//
//                        loans.setStatus(LoanStatus.FAILED.name());
//                    }
//                }
//            }
//
//        } catch (Exception ex) {
//            log.error("Exception occurred : {} ", ex.getMessage());
//            throw new ApplicationException("Error occurred during payment webhook notification");
//        }
//    }


    public void processSubscriptionUpdate(MultiValueMap<String, String> data) {

        //String eventName = data.get("cf_event").get(0);
        //String lastStatus = data.get("cf_lastStatus").get(0);
        String currentStatus = data.get("cf_status") != null ? data.get("cf_status").get(0) : "";
        LocalDate today = LocalDate.now();

        if(StringUtils.isEmpty(currentStatus))
            currentStatus = data.get("cf_authStatus") != null ? data.get("cf_authStatus").get(0) : "";

        // to handle SUBSCRIPTION_PAYMENT_DECLINED which is coming when we raise payment for mandates which are cancelled
        // by user but subscription remains active at cashfree.
        // Hence, we call the payment but because mandate is cancelled so we receive payment notification in subscription webhook
        String cfEvent = data.get("cf_event") != null ? data.get("cf_event").get(0) : "";

        if(StringUtils.isEmpty(currentStatus) && !StringUtils.isEmpty(cfEvent))
            currentStatus = cfEvent;

        if(StringUtils.isEmpty(currentStatus)) {
            log.info("Incoming event not to be used");
            return;
        }

        String subscriptionId = data.get("cf_subscriptionId").get(0);
        String subReferenceId = data.get("cf_subReferenceId").get(0);
        //String signature = data.get("signature").get(0);

        try {

            Loans loan = loanService.getLoansBySubRefId(Integer.valueOf(subReferenceId)).get();

            User borrower = userRepository.findById(loan.getBorrowerId()).get();

            String borrowerName = borrower.getFirstName();

            if(StringUtils.isNotEmpty(borrower.getLastName()))
                borrowerName = borrowerName + " " + borrower.getLastName();

            if(currentStatus.equals("ACTIVE")) {
//                lineOfCredit.setStatus(LineOfCreditStatus.ACTIVE.name());
//                lineOfCredit = lineOfCreditService.saveLineOfCredit(lineOfCredit);

//                Loans loan = loanService.getLoansByLocId(lineOfCredit.getId()).get();

                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());
                BigDecimal rewards = BigDecimal.ZERO;



                Optional<RepaymentAttempts> repaymentAttemptsOptional = Optional.empty();


                if(loan.getStatus().equals(LoanStatus.INITIALIZED.name())) {

                    repaymentAttemptsOptional = repaymentAttemptsRepository.findByLoanIdAndStatus(loan.getId(), RepaymentAttemptStatus.INITIATED.name());

                    if(loan.getIsPostPaid().equals(Boolean.FALSE)) {
                        Collections.sort(repaymentSchedules);

                        if(!CollectionUtils.isEmpty(repaymentSchedules)) {
                            RepaymentSchedule rs = repaymentSchedules.get(0);

                            // if user has selected current month for setting up payment
                            if(rs.getUpdatedDateExpected().equals(LocalDate.now())) {
                                rs.setStatus(RepaymentStatus.PAID.name());
                                repaymentScheduleService.saveRepaymentScheduleObj(rs);
                            }

                            /*
                            For pre-paid/recurring subscriptions created with coupons where we have created multiple repayments schedules already as per last applied coupon
                             */
                            if(repaymentSchedules.size() > 1) {
                                for (RepaymentSchedule obj : repaymentSchedules) {
                                    if (obj.getStatus().equals(RepaymentStatus.INITIALIZED.name())) {
                                        obj.setStatus(RepaymentStatus.ACTIVE.name());
                                        repaymentScheduleService.saveRepaymentScheduleObj(obj);

                                        rewards = rewards.add(obj.getDiscount());
                                    }
                                }
                            }
                            /*
                            For all other scenarios where there is no next repayments i.e. only one exists. so we need to create next one
                             */
                            else {
                                List<InstallmentDiscount> installmentDiscounts = installmentDiscountRepository.findByLoanId(loan.getId());
                                Double discountAmount = 0D;

                                if(discountUtils.isMembershipDiscount(loan.getDiscountCode())) {
                                    for (InstallmentDiscount obj : installmentDiscounts) {
                                        if (Objects.equals(obj.getInstallmentNumber(), loan.getInstallmentCount())) {
                                            discountAmount = obj.getDiscountAmount();
                                            obj.setIsApplied(Boolean.TRUE);
                                            installmentDiscountRepository.save(obj);
                                            break;
                                        }
                                    }
                                } else if(discountUtils.isRecurringDiscount(loan.getDiscountCode())) {
//                                    Double loanAmount = loan.getLoanAmount().doubleValue();
//                                    Double chargeAmount = loanAmount.compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT : loanAmount;
//                                    discountAmount = discountUtils.calculateDiscountAmountWithoutValidation(loan.getDiscountCode(), chargeAmount);

                                    // we are setting discount to same as current processed schedule as this is already calculated.
                                    discountAmount = rs.getDiscount().doubleValue();

                                }

                                LocalDate payDate = dateUtils.nextScheduleDate(loan.getTenure(), rs.getUpdatedDateExpected());
                                LocalDate nextScheduleDate = dateUtils.nextScheduleDate(loan.getTenure(), rs.getRepaymentDateExpected());

                                User lender = userRepository.findById(loan.getLenderId()).get();
                                if(StringUtils.isNotEmpty(lender.getCategory()) && lender.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY) && loan.getSocietyFlatId() != null) {
                                    payDate = payDate.withDayOfMonth(1);
                                    nextScheduleDate = nextScheduleDate.withDayOfMonth(1);
                                }

                                SchedulePaymentDto schedulePaymentDto = SchedulePaymentDto.builder()
                                        .amount(rs.getRepaymentAmountExpected().doubleValue())
                                        .paymentDate(nextScheduleDate)
                                        .updatedPaymentDate(payDate)
                                        .discountAmount(discountAmount)
                                        .build();

                                repaymentScheduleService.createReceiveRepaymentSchedule(loan.getId(), schedulePaymentDto, repaymentSchedules.size() + 1, RepaymentStatus.ACTIVE, PartnerEnum.CASHFREE, loan.getSocietyFlatId());

                                Integer installmentCount = loan.getInstallmentCount() != null ? loan.getInstallmentCount() : 0;
                                installmentCount++;
                                loan.setInstallmentCount(installmentCount);
                                loan = loanService.saveLoansObj(loan);

                            }
                        }

//                            LocalDate nextScheduleDate = dateUtils.nextScheduleDate(loan.getTenure(), loan.getStartDate());
//                            SchedulePaymentDto schedulePaymentDto = SchedulePaymentDto.builder()
//                                    .amount(loan.getLoanAmount().doubleValue())
//                                    .paymentDate(nextScheduleDate)
//                                    .build();
//                            repaymentScheduleService.createReceiveRepaymentSchedule(loan.getId(), schedulePaymentDto, repaymentSchedules.size() + 1);


                        }
                        if(repaymentAttemptsOptional.isPresent()) {
                            RepaymentAttempts repaymentAttempts = repaymentAttemptsOptional.get();
                            repaymentAttempts.setStatus(RepaymentAttemptStatus.SUCCESS.name());
                            repaymentAttemptsRepository.save(repaymentAttempts);
                        }
                }

                loan.setStatus(LoanStatus.ACTIVE.name());
                loan = loanService.saveLoansObj(loan);

                loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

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

                if(repaymentAttemptsOptional.isPresent()) {
                    RepaymentAttempts repaymentAttempts = repaymentAttemptsOptional.get();
                    repaymentAttempts.setStatus(RepaymentAttemptStatus.SUCCESS.name());
                    repaymentAttemptsRepository.save(repaymentAttempts);
                }



                // logic to update schedules to active in case a paused schedule is marked active again.
                // in that case we only to make those schedule active whose repayment date is greater than today
                // i.e. as today user has marked the schedule as active.
                // this works for post paid first time activation as well as all next split payments are greater than today's date
                for (RepaymentSchedule schedule : repaymentSchedules) {
                    if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())
                            && schedule.getUpdatedDateExpected().isAfter(today)) {
                        schedule.setStatus(RepaymentStatus.ACTIVE.name());
                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                    }
                }

            } else if(currentStatus.equals("SUBSCRIPTION_PAYMENT_DECLINED")) {
                String merchantTxnId = data.get("cf_merchantTxnId").get(0);
                String paymentReason = "";

                if(data.get("cf_reasons") != null) {
                    paymentReason = data.get("cf_reasons").get(0);
                }

                Optional<RepaymentSchedule> optionalRepaymentSchedule = repaymentScheduleService.findByCfMerchantTrxId(merchantTxnId);
                Optional<RepaymentAttempts> repaymentAttemptsOptional = repaymentAttemptsRepository.findByPaymentId(merchantTxnId);
                RepaymentAttempts repaymentAttempts = null;

                if(repaymentAttemptsOptional.isPresent()) {
                    repaymentAttempts = repaymentAttemptsOptional.get();
                }

                if(repaymentAttempts != null) {
                    repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());

                    if(StringUtils.isNotEmpty(paymentReason)) {
                        if(paymentReason.contains("INSUFFICIENT FUNDS")) {
                            repaymentAttempts.setDescription("Insufficient funds in user bank account.");
                        }
                    } else
                        repaymentAttempts.setDescription("Payment was declined from user mandate");

                    repaymentAttemptsRepository.save(repaymentAttempts);
                }

                RepaymentSchedule schedule = optionalRepaymentSchedule.get();
                schedule.setStatus(RepaymentStatus.CANCELLED.name());

                if(StringUtils.isNotEmpty(paymentReason)) {
                    if(paymentReason.contains("INSUFFICIENT FUNDS")) {
                        schedule.setRemarks("Insufficient funds in user bank account.");
                    }
                } else
                    schedule.setRemarks("Payment was declined from user mandate");

                repaymentScheduleService.saveRepaymentScheduleObj(schedule);

            } else if(currentStatus.equals("CANCELLED")
                    || currentStatus.equals("CUSTOMER_CANCELLED")) {

                // handle scenario where user has marked the loan as paid by cash and we cancel cashfree subscription
                // here we don't want to cancel our loans rather keep them as PAID
                if (!loan.getStatus().equals(LoanStatus.PAID.name())
                        && !loan.getStatus().equals(LoanStatus.CANCELLED.name())) {
                    loan.setStatus(LoanStatus.CANCELLED.name());
                    loan = loanService.saveLoansObj(loan);
                    loansStagesService.createLoanStage(loan.getId(), loan.getStatus());
                }

                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

                BigDecimal rewards = BigDecimal.ZERO;

                for (RepaymentSchedule schedule : repaymentSchedules) {
                    if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())) {
                        schedule.setStatus(RepaymentStatus.CANCELLED.name());

                        rewards = rewards.add(schedule.getDiscount());

                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                    }
                }

                if(loan.getSocietyFlatId() != null) {
                    log.info("Removing society tenantId : {} , in society flatId : {} ", loan.getBorrowerId(), loan.getSocietyFlatId());
                    societyService.removeSocietyFlatTenant(loan.getSocietyFlatId());

                    Optional<SocietyDetails> societyDetailsOptional = societyDetailsRepository.findByAdminId(loan.getLenderId());
                    if(societyDetailsOptional.isPresent()) {
                        SocietyDetails societyDetails = societyDetailsOptional.get();
                        BigDecimal usedBudget = societyDetails.getUsedBudget();

                        usedBudget = usedBudget.subtract(rewards);

                        int onboardedUsers = societyDetails.getOnboardedUsers();
                        onboardedUsers--;
                        societyDetails.setOnboardedUsers(onboardedUsers);

                        societyDetails.setUsedBudget(usedBudget);
                        societyDetailsRepository.save(societyDetails);
                    }

                }

            } else if(currentStatus.equals("CUSTOMER_PAUSED")) {

                loan.setStatus(LoanStatus.PAUSED.name());
                loan = loanService.saveLoansObj(loan);

                loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

                for (RepaymentSchedule schedule : repaymentSchedules) {
                    if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())) {
                        schedule.setStatus(RepaymentStatus.PAUSED.name());
                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                    }
                }
            } else if(currentStatus.equals("EXPIRED")) {

                if(!loan.getStatus().equals(LoanStatus.PAID.name())) {
                    loan.setStatus(LoanStatus.EXPIRED.name());
                    loan = loanService.saveLoansObj(loan);
                    loansStagesService.createLoanStage(loan.getId(), loan.getStatus());
                }

                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

                for (RepaymentSchedule schedule : repaymentSchedules) {
                    if(!schedule.getStatus().equals(RepaymentStatus.PAID.name())) {
                        schedule.setStatus(RepaymentStatus.EXPIRED.name());
                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                    }
                }
            }

        } catch (Exception ex) {

            ex.printStackTrace();
            log.error(ex.toString());

            log.error("Error in updating subscription : {} , status : {} ", subscriptionId, currentStatus);

        }


        log.info("subscription id : {} , current Status : {} ", subscriptionId, currentStatus);


    }


    public void processPaymentNewNotification(WebhookResponse response) throws ApplicationException {

        log.info("Process Payment New Notification Webhook service called ... {} ", response);

        LocalDate todayDate = LocalDate.now();
        LocalDate yesterday = todayDate.minusDays(1);
        LocalDate tomorrow = todayDate.plusDays(1);

        try {

            CashFreeWebhook newWebhook = CashFreeWebhook.builder()
                    .response(response)
                    .event_time(response.getEventTime())
                    .build();

          //  cashFreeRepository.save(newWebhook);

            log.info("processPaymentNotification Cashfree Webhook notification saved ... ");

            String paymentStatus = response.getData().getPayment().getPaymentStatus();

            String paymentMessage = StringUtils.isNotEmpty(response.getData().getPayment().getPaymentMessage())
                    ? response.getData().getPayment().getPaymentMessage() : "";

            Double paidAmount = Double.valueOf(response.getData().getPayment().getPaymentAmount());

//            String borrowerPhone = response.getData().getCustomerDetails().getCustomerPhone();

            String merchantTrxId = response.getData().getOrder().getOrderId();

            Optional<RepaymentSchedule> optionalRepaymentSchedule = repaymentScheduleService.findByCfMerchantTrxId(merchantTrxId);
//            Optional<User> optionalUser = userRepository.findByPhoneNumberAndIsActiveTrue(borrowerPhone);
//            User borrower = optionalUser.get();

            Optional<RepaymentAttempts> repaymentAttemptsOptional = repaymentAttemptsRepository.findByPaymentId(merchantTrxId);
            RepaymentAttempts repaymentAttempts = null;

            if(repaymentAttemptsOptional.isPresent()) {
                repaymentAttempts = repaymentAttemptsOptional.get();
            }


            log.info("processPaymentNotification CF transactionid : {}, paymentStatus : {} ", merchantTrxId, paymentStatus);

            if(optionalRepaymentSchedule.isPresent()) {

                RepaymentSchedule schedule = optionalRepaymentSchedule.get();
                log.info("Processing repayment for schedule : {} ", schedule.getId());

                Optional<Loans> optionalLoans = loanService.getLoansById(schedule.getLoanId());
                Loans loans = optionalLoans.get();

                if(paymentStatus.equalsIgnoreCase("SUCCESS")) {

                    log.info("processPaymentNotification CHARGE Status received SUCCESS ");

                    if(loans.getStatus().equals(LoanStatus.PAID.name()) && loans.getIsCashClosure() == Boolean.TRUE) {
                        // loan pre cash closure


                    }

                    schedule.setStatus(RepaymentStatus.PAID.name());
                    schedule.setRepaymentAmountPaid(schedule.getRepaymentAmountExpected());
                    schedule.setRepaymentDatePaid(todayDate);
                    schedule = repaymentScheduleService.saveRepaymentScheduleObj(schedule);


                    if(repaymentAttempts != null) {
                        repaymentAttempts.setStatus(RepaymentAttemptStatus.SUCCESS.name());
                        repaymentAttemptsRepository.save(repaymentAttempts);
                    }

                    log.info("processPaymentNotification Payment Schedule status set to PAID, ID : {}", schedule.getId());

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
                        loans.setFinalPaymentDate(todayDate);
                        loanService.saveLoansObj(loans);
                        loansStagesService.createLoanStage(loans.getId(), loans.getStatus());

                        // Send SMS notifications for payment completion
                        try {
                            // Fetch lender and borrower information
                            Optional<User> optionalLender = userRepository.findById(loans.getLenderId());
                            Optional<User> optionalBorrower = userRepository.findById(loans.getBorrowerId());
                            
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
                                        schedule.getRepaymentAmountPaid(),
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
                                                "₹" + schedule.getRepaymentAmountPaid() + " received from " + borrowerName + ".",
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
                                        schedule.getRepaymentAmountPaid(),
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
                                                "₹" + schedule.getRepaymentAmountPaid() + " paid to " + lenderBusinessName + ".",
                                                "TransactionLog",
                                                params
                                        );
                                        log.info("Firebase notification sent to borrower {}", borrower.getId());
                                    } catch (Exception fcmEx) {
                                        log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
                                    }
                                }
                            } else {
                                log.warn("Could not fetch lender or borrower information for loan: {}", loans.getId());
                            }
                        } catch (Exception smsEx) {
                            log.error("Error sending payment notification SMS for loan: {}", loans.getId(), smsEx);
                        }

                        try {
                            cancelSubscription(loans.getSubscriptionId());
                        } catch (Exception ex) {
                            log.error("Error occurred during cancellation of subscription ", ex);
                        }

                    }
                    if(isLoanFailed) {
                        loans.setStatus(LoanStatus.FAILED.name());
                        loanService.saveLoansObj(loans);
                        loansStagesService.createLoanStage(loans.getId(), loans.getStatus());
                    }
                } else if(paymentStatus.equalsIgnoreCase("FAILED")) {

                    if(loans.getStatus().equals(LoanStatus.PAID.name())
                            || loans.getStatus().equals(LoanStatus.CANCELLED.name())) {

                        if(repaymentAttempts != null) {
                            repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                            repaymentAttempts.setDescription("Transaction is been marked " + loans.getStatus() + " by merchant");
                            repaymentAttemptsRepository.save(repaymentAttempts);
                        }
                        log.info("Skipping failed repayment as loan status is {} : ", loans.getStatus());
                        return;
                    }

                    if(loans.getStatus().equals(LoanStatus.PAUSED.name())) {

                        if(repaymentAttempts != null) {
                            repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                            repaymentAttempts.setDescription("Transaction is been marked " + loans.getStatus() + " by merchant");
                            repaymentAttemptsRepository.save(repaymentAttempts);
                        }

                        LocalDate paymentDate = schedule.getUpdatedDateExpected();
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
                        schedule.setUpdatedDateExpected(nextPaymentDate);
                        schedule.setStatus(RepaymentStatus.FAILED.name());
                        schedule.setRemarks("Payment request was declined from user mandate");
                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);
                    }

                    log.info("processPaymentNotification CHARGE Status received FAILED ");
                    schedule.setStatus(RepaymentStatus.FAILED.name());

                    // Logic to set next payment date as available date in case of failed status
                    LocalDate paymentDate = schedule.getUpdatedDateExpected();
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

                    if(StringUtils.isNotEmpty(paymentMessage)) {
                        if(paymentMessage.contains("INSUFFICIENT FUNDS")) {
                            schedule.setRemarks("Insufficient funds in user bank account.");
                        }
                    }

                    schedule.setUpdatedDateExpected(nextPaymentDate);
                    //schedule.setRetryCount(schedule.getRetryCount() + 1);

                    repaymentScheduleService.saveRepaymentScheduleObj(schedule);

                    if(repaymentAttempts != null) {
                        repaymentAttempts.setStatus(RepaymentAttemptStatus.FAILED.name());
                        repaymentAttemptsRepository.save(repaymentAttempts);
                    }

                    loans.setStatus(LoanStatus.FAILED.name());
                    loanService.saveLoansObj(loans);
                    loansStagesService.createLoanStage(loans.getId(), loans.getStatus());

                }

            }

//            else {
//                log.info("processPaymentNotification Payment Type received AUTH ");
//
//                Optional<LineOfCredit> optionalLineOfCredit = lineOfCreditService.getLatestLineOfCreditByBorrower(borrower.getId());
//
//                if (optionalLineOfCredit.isEmpty())
//                    throw new Exception("Error fetching Line of Credit with borrower id : " + borrower.getId());
//
//                LineOfCredit lineOfCredit = optionalLineOfCredit.get();
//
//                log.info("processPaymentNotification Line Of Credit fetched : {} ", lineOfCredit.getId());
//
//                Optional<Loans> loansOptional = loanService.getLoansByLocId(lineOfCredit.getId());
//
//                if (loansOptional.isEmpty())
//                    throw new Exception("Error fetching Loan with LOC ID : " + lineOfCredit.getId());
//
//                Loans loans = loansOptional.get();
//
//                log.info("processPaymentNotification Loan details fetched : {} ", loans.getId());
//
//                List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loans.getId());
//
//                if (paymentStatus.equalsIgnoreCase("SUCCESS")) {
//                    log.info("processPaymentNotification AUTH Status received SUCCESS ");
//
//                    for (RepaymentSchedule schedule : repaymentSchedules) {
//                        schedule.setStatus(RepaymentStatus.PENDING.name());
//                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);
//                    }
//
//                    lineOfCredit.setStatus(LineOfCreditStatus.ACTIVE.name());
//                    loans.setStatus(LoanStatus.ACTIVE.name());
//
//                } else if (paymentStatus.equalsIgnoreCase("FAILED")) {
//                    log.info("processPaymentNotification AUTH Status received FAILED ");
//
//                    for (RepaymentSchedule schedule : repaymentSchedules) {
//                        schedule.setStatus(RepaymentStatus.FAILED.name());
//                        repaymentScheduleService.saveRepaymentScheduleObj(schedule);
//                    }
//
//                    loans.setStatus(LoanStatus.FAILED.name());
//
//                    // lineOfCredit.setStatus(LineOfCreditStatus.EXPIRED.name());
//                }
//                loans = loanService.saveLoansObj(loans);
//                lineOfCredit = lineOfCreditService.saveLineOfCredit(lineOfCredit);
//
//                log.info("processPaymentNotification Loan status updated : {} ", loans.getStatus());
//            }

        } catch (Exception ex) {
            ex.printStackTrace();
            log.error("Exception occurred : {} ", ex.getMessage());
            throw new ApplicationException("Error occurred during payment webhook notification");
        }
    }

    public void cancelSubscription(String subscriptionId) throws ApplicationException {
        log.info("subscription id {} ", subscriptionId);

        String url = "";
        url = cancelSubscriptionUrl.replace("{subscriptionId}", subscriptionId);

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type", "application/json");
        builder.add("x-api-version", "2023-08-01");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        CancelSubscriptionRequest request = CancelSubscriptionRequest.builder()
                .subscriptionId(subscriptionId)
                .action("CANCEL")
                .build();

        CancelSubscriptionResponse response = httpService.executePost(url, headers,
                request, new TypeReference<>() {
                });

        log.info("Cancel Subscription response details : {} ", response.getSubscriptionStatus());

    }
}
