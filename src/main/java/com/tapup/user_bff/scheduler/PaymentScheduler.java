package com.tapup.user_bff.scheduler;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tapup.user_bff.app_enum.LoanStatus;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.app_enum.RepaymentAttemptStatus;
import com.tapup.user_bff.app_enum.RepaymentStatus;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.constants.ApplicationConstant;
import com.tapup.user_bff.dto.cashfree.request.ChargeRequest;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CreatePaymentNewRequest;
import com.tapup.user_bff.dto.cashfree.response.ChargeSubscriptionResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CreatePaymentNewResponse;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.dto.request.SendOtpRequest;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.model.mongo.SubscriptionDetails;
import com.tapup.user_bff.repository.*;
import com.tapup.user_bff.service.AuthService;
import com.tapup.user_bff.service.RepaymentScheduleService;
import com.tapup.user_bff.utils.DateUtils;
import com.tapup.user_bff.utils.DiscountUtils;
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
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.tapup.user_bff.constants.ApplicationConstant.*;

@Component
@Slf4j
@ConditionalOnProperty(name = "scheduler.payment.enabled", havingValue = "true", matchIfMissing = false)
public class PaymentScheduler {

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

    @Value("${cashfree.subscriptioncharge.url}")
    private String cashFreeSubscriptionChargeUrl;

    @Value("${cashfree.subscriptioncharge.new.url}")
    private String cashFreeSubscriptionNewChargeUrl;

    @Value("${cashfree.client.id}")
    private String cashFreeClientId;

    @Value("${cashfree.client.secret}")
    private String cashFreeClientSecret;


    @Autowired
    public PaymentScheduler(RepaymentScheduleRepository repaymentScheduleRepository,
                            RepaymentAttemptsRepository repaymentAttemptsRepository,
                            LoansRepository loansRepository, LineOfCreditRepository lineOfCreditRepository,
                            HttpService httpService,
                            AuthService authService,
                            DateUtils dateUtils,
                            RepaymentScheduleService repaymentScheduleService,
                            InstallmentDiscountRepository installmentDiscountRepository,
                            DiscountUtils discountUtils,
                            UserRepository userRepository) {
        this.repaymentScheduleRepository = repaymentScheduleRepository;
        this.repaymentAttemptsRepository = repaymentAttemptsRepository;
        this.loansRepository = loansRepository;
        this.lineOfCreditRepository = lineOfCreditRepository;
        this.httpService = httpService;
        this.authService = authService;
        this.dateUtils = dateUtils;
        this.repaymentScheduleService = repaymentScheduleService;
        this.installmentDiscountRepository = installmentDiscountRepository;
        this.discountUtils = discountUtils;
        this.userRepository = userRepository;
    }

    // every 9 A.M.
    //@Scheduled(cron = "0 0 9 ? * *", zone = "Asia/Kolkata")
    // every 1 minute
    //@Scheduled(cron = "0 */1 * ? * *")

    // Every 10 minutes starting from 7 AM till 5:50 PM
    @Scheduled(cron = "0 0/10 6-23 * * *", zone = "Asia/Kolkata")
    public void execute() throws InterruptedException, ApplicationException {

        log.info("Payment Scheduler started....");

//        SendOtpRequest sendOtpRequest = SendOtpRequest.builder().phoneNumber("0000000005").build();
//        authService.sendOtp(sendOtpRequest);

        DateTimeFormatter CUSTOM_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        Pageable nextDatePageable = PageRequest.of(0, 1);

        LocalDate today = LocalDate.now();
        int year = today.getYear();
        int month = today.getMonthValue();
        int date = today.getDayOfMonth();
        //log.info(" {} - {} - {} ", year, month, date);

        String todayDateStr = today.format(CUSTOM_FORMATTER);

        //log.info("Today date : {} ", todayDateStr);

        LocalDate tomorrow = today.plusDays(1L);

        String tomorrowDateStr = tomorrow.format(CUSTOM_FORMATTER);

        log.info("Tomorrow date : {} ", tomorrowDateStr);
        int pageNumber = 0;
        int pageSize = 50;
        int counter = 0;

        List<String> status = new ArrayList<>();
        status.add(RepaymentStatus.ACTIVE.name());
        status.add(RepaymentStatus.FAILED.name());
        status.add(RepaymentStatus.PAUSED.name());

        Sort sort = Sort.by(Sort.Order.desc("createdAt"));
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        Page<RepaymentSchedule> repaymentSchedules = repaymentScheduleRepository.findByDateAndStatusesAndPartnerWithRetryLimit(tomorrow, status, PartnerEnum.CASHFREE.name(), 2, pageable);

        log.info("repayment schedule size : {} ", repaymentSchedules.getContent().size());

        while (!CollectionUtils.isEmpty(repaymentSchedules.getContent())) {

            for (RepaymentSchedule repaymentSchedule : repaymentSchedules.getContent()) {

                counter++;

                try {
                    Loans loans = loansRepository.findById(repaymentSchedule.getLoanId()).get();
                    LineOfCredit lineOfCredit = lineOfCreditRepository.findById(loans.getLocId()).get();


                    if(repaymentSchedule.getStatus().equals(RepaymentStatus.ACTIVE.name()) ||
                            repaymentSchedule.getStatus().equals(RepaymentStatus.FAILED.name())) {
                        log.info("charge details loan ID : {}, repayment schedule ID : {}, amount : {}, Repayment Date : {} ", loans.getId(),
                                repaymentSchedule.getId(), repaymentSchedule.getRepaymentAmountExpected(), repaymentSchedule.getUpdatedDateExpected());
                        processNewChargeFlow(loans, lineOfCredit, repaymentSchedule);
                    } else if(repaymentSchedule.getStatus().equals(RepaymentStatus.PAUSED.name())) {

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
                        repaymentSchedule = repaymentScheduleRepository.save(repaymentSchedule);

                        RepaymentAttempts attempts = RepaymentAttempts.builder()
                                .loanId(repaymentSchedule.getLoanId())
                                .repaymentScheduleId(repaymentSchedule.getId())
                                .paymentId(UUID.randomUUID().toString())
                                .repaymentDateAttempt(today)
                                .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
                                .status(RepaymentAttemptStatus.FAILED.name())
                                .cfPaymentId(null)
                                .cfSubscriptionId(loans.getSubRefId().toString())
                                .paymentType("CHARGE")
                                .amount(repaymentSchedule.getRepaymentAmountExpected())
                                .discount(repaymentSchedule.getDiscount())
                                .description(ApplicationConstant.TRANSACTION_PAUSED_MESSAGE)
                                .partner(PartnerEnum.CASHFREE.name())
                                .build();

                        repaymentAttemptsRepository.save(attempts);

                    }
                } catch (ApplicationException ex) {
                    log.error("Exception occurred in payment scheduler : {} ", ex.toString());
                }
            }

            if(counter >= 50 && counter < 100) {

                log.info("Sleep for 2 minutes... ");
                Thread.sleep(120000L);

                pageNumber++;
                pageable = PageRequest.of(pageNumber, pageSize, sort);

                repaymentSchedules = repaymentScheduleRepository.findByDateAndStatusesAndPartnerWithRetryLimit(tomorrow, status, PartnerEnum.DECENTRO.name(), 2, pageable);

            } else
                repaymentSchedules = Page.empty();  // process 100 repayments every 10 minutes
        }

        log.info("Payment Scheduler end ...");

    }

    public void processNewChargeFlow(Loans loans, LineOfCredit lineOfCredit, RepaymentSchedule repaymentSchedule) throws ApplicationException {

        List<InstallmentDiscount> installmentDiscounts = installmentDiscountRepository.findByLoanId(loans.getId());

        if(loans.getIsPostPaid().equals(Boolean.FALSE)) {

            LocalDate nextPaymentDate = dateUtils.nextScheduleDate(loans.getTenure(), repaymentSchedule.getRepaymentDateExpected());

            Sort sort = Sort.by(Sort.Order.desc("createdAt"));
            Pageable pageable = PageRequest.of(0, 1, sort);
            Page<RepaymentSchedule> nextPaymentSchedulePage = repaymentScheduleRepository.findByOriginalDateAndLoanId(nextPaymentDate, loans.getId(),pageable);

            if(CollectionUtils.isEmpty(nextPaymentSchedulePage.getContent())) {

                int counter = 0;
                LocalDate updatedNextPaymentDate = null;

                while(true) {
                    updatedNextPaymentDate = nextPaymentDate.plusDays(counter);
                    Pageable pageable_updated = PageRequest.of(0, 1);
                    Page<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.findByDateAndLoanId(updatedNextPaymentDate, loans.getId(), pageable_updated);
                    if(CollectionUtils.isEmpty(repaymentSchedules.getContent())) {
                        break;
                    }
                    counter++;
                }

                Double discountAmount = 0D;

//                if(discountUtils.isMembershipDiscount(loans.getDiscountCode())) {
//                    for (InstallmentDiscount obj : installmentDiscounts) {
//                        if (Objects.equals(obj.getInstallmentNumber(), loans.getInstallmentCount())) {
//                            discountAmount = obj.getDiscountAmount();
//                            obj.setIsApplied(Boolean.TRUE);
//                            installmentDiscountRepository.save(obj);
//                            break;
//                        }
//                    }
//                } else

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
                    if (repaymentAmount.compareTo(CHARGE_LIMIT) > 0) {
                        schedulePaymentDto = SchedulePaymentDto.builder()
                                .amount(CHARGE_LIMIT)
                                .paymentDate(nextPaymentDate)
                                .updatedPaymentDate(updatedNextPaymentDate)
                                .discountAmount(discountAmount)
                                .build();
                    } else {
                        schedulePaymentDto = SchedulePaymentDto.builder()
                                .amount(repaymentAmount)
                                .paymentDate(nextPaymentDate)
                                .updatedPaymentDate(updatedNextPaymentDate)
                                .discountAmount(discountAmount)
                                .build();
                    }

                    repaymentAmount = repaymentAmount - CHARGE_LIMIT;
                    discountAmount = 0D;
                    nextPaymentDate = nextPaymentDate.plusDays(1L);

                    counter = 0;
                    while(true) {
                        updatedNextPaymentDate = nextPaymentDate.plusDays(counter);
                        Pageable pageable_updated = PageRequest.of(0, 1);
                        Page<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.findByDateAndLoanId(updatedNextPaymentDate, loans.getId(), pageable_updated);
                        if(CollectionUtils.isEmpty(repaymentSchedules.getContent())) {
                            break;
                        }
                        counter++;
                    }

                    schedulePaymentDtos.add(schedulePaymentDto);
                }

                int i = repaymentScheduleService.getRepaymentsByLoanId(loans.getId()).size();


                for(SchedulePaymentDto dto : schedulePaymentDtos) {
                    repaymentScheduleService.createReceiveRepaymentSchedule(loans.getId(), dto, ++i, RepaymentStatus.ACTIVE, PartnerEnum.CASHFREE, loans.getSocietyFlatId());
                }


                Integer installmentCount = loans.getInstallmentCount() != null ? loans.getInstallmentCount() : 0;
                installmentCount++;
                loans.setInstallmentCount(installmentCount);
                loans = loansRepository.save(loans);

            }
        }

        String merchantTrxId = UUID.randomUUID().toString();
        DateTimeFormatter CUSTOM_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate today = LocalDate.now();

        String url = cashFreeSubscriptionNewChargeUrl;

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type", "application/json");
        builder.add("x-api-version", "2023-08-01");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        ZonedDateTime indiaTime = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));
        ZonedDateTime tomorrowTime = indiaTime.plusDays(1);



        CreatePaymentNewRequest request = CreatePaymentNewRequest.builder()
                .subscriptionId(loans.getSubscriptionId())
                .paymentId(merchantTrxId)
                .paymentAmount(repaymentSchedule.getRepaymentAmountExpected().subtract(repaymentSchedule.getDiscount()))
                .paymentRemarks("Auto Pay Installment")
                .paymentType("CHARGE")
                .build();

        request.setPaymentScheduleDate(tomorrowTime.toOffsetDateTime());

        log.info("charge request : {} ", request);
        CreatePaymentNewResponse response = null;

        try {
            response = httpService.executePost(url, headers,
                    request, new TypeReference<>() {
                    });
        } catch (ApplicationException ex) {
            updateFailedRepayment(repaymentSchedule, merchantTrxId, FAILED_TO_REQUEST_PAYMENT);
            log.error("Failed to initiate payment Request : {} ", ex.getMessage());
        }

        log.info("Charge response : {}", response);

        if (response == null) {
            updateFailedRepayment(repaymentSchedule, merchantTrxId, FAILED_TO_REQUEST_PAYMENT);
            throw new ApplicationException("Subscription charge api with no response", HttpStatus.INTERNAL_SERVER_ERROR);
        } else if (!StringUtils.isEmpty(response.getType())) {
            updateFailedRepayment(repaymentSchedule, merchantTrxId, response.getType());
            throw new ApplicationException("Subscription charge not initiated", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        RepaymentAttempts attempts = RepaymentAttempts.builder()
                .loanId(repaymentSchedule.getLoanId())
                .repaymentScheduleId(repaymentSchedule.getId())
                .paymentId(merchantTrxId)
                .repaymentDateAttempt(today)
                .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
                .status(RepaymentAttemptStatus.INITIATED.name())
                .cfPaymentId(response.getCfPaymentId())
                .cfSubscriptionId(loans.getSubRefId().toString())
                .paymentType("CHARGE")
                .amount(repaymentSchedule.getRepaymentAmountExpected())
                .discount(repaymentSchedule.getDiscount())
                .partner(PartnerEnum.CASHFREE.name())
                .description(null)
                .build();

        repaymentAttemptsRepository.save(attempts);

        repaymentSchedule.setStatus(RepaymentStatus.INITIATED.name());
        repaymentSchedule.setCashFreePaymentId(response.getCfPaymentId());
        repaymentSchedule.setCashFreeMerchantTrxId(merchantTrxId);
        repaymentSchedule.setRetryCount(repaymentSchedule.getRetryCount() != null ? repaymentSchedule.getRetryCount() + 1 : 0);
        repaymentScheduleRepository.save(repaymentSchedule);
    }


    public void updateFailedRepayment(RepaymentSchedule repaymentSchedule, String merchantTrxId, String description) {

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
        loansRepository.save(loans);

        RepaymentAttempts attempts = RepaymentAttempts.builder()
                .loanId(repaymentSchedule.getLoanId())
                .repaymentScheduleId(repaymentSchedule.getId())
                .paymentId(merchantTrxId)
                .repaymentDateAttempt(today)
                .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
                .status(RepaymentAttemptStatus.FAILED.name())
                .cfPaymentId(null)
                .cfSubscriptionId(loans.getSubRefId() != null ? loans.getSubRefId().toString() : null)
                .paymentType("CHARGE")
                .amount(repaymentSchedule.getRepaymentAmountExpected())
                .discount(repaymentSchedule.getDiscount())
                .description(description)
                .partner(PartnerEnum.CASHFREE.name())
                .build();
        repaymentAttemptsRepository.save(attempts);

    }



    //    public void processOldChargeFlow(Loans loans, LineOfCredit lineOfCredit, SubscriptionDetails subscriptionDetails, RepaymentSchedule repaymentSchedule) throws ApplicationException {
//        String merchantTrxId = UUID.randomUUID().toString();
//        DateTimeFormatter CUSTOM_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
//        LocalDate today = LocalDate.now();
//
//        String url = cashFreeSubscriptionChargeUrl;
//        url = url + subscriptionDetails.getCfSubscriptionId() + "/charge";
//
//        Headers.Builder builder = new Headers.Builder();
//        builder.add("X-Client-Id", cashFreeClientId);
//        builder.add("X-Client-Secret", cashFreeClientSecret);
//        builder.add("content-type", "application/json");
//        Headers headers = builder.build();
//
//
//        String dateStr = repaymentSchedule.getUpdatedDateExpected().format(CUSTOM_FORMATTER);
//
//
//        ChargeRequest request = ChargeRequest.builder()
//                .amount(repaymentSchedule.getRepaymentAmountExpected().floatValue())
//                .remarks("Charge request " + merchantTrxId)
//                .merchantTxnId(merchantTrxId)
//                .scheduledOn(dateStr)
//                .build();
//
//
//        log.info("charge request : {} ", request);
//
//        ChargeSubscriptionResponse response = httpService.executePost(url, headers,
//                request, new TypeReference<>() {
//                });
//
//
//        log.info("Charge response : {}", response);
//
//        if (response == null) {
//
//            RepaymentAttempts attempts = RepaymentAttempts.builder()
//                    .loanId(repaymentSchedule.getLoanId())
//                    .repaymentScheduleId(repaymentSchedule.getId())
//                    .paymentId(merchantTrxId)
//                    .repaymentDateAttempt(today)
//                    .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
//                    .status(RepaymentAttemptStatus.FAILED)
//                    .cfPaymentId(null)
//                    .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
//                    .paymentType("CHARGE")
//                    .amount(repaymentSchedule.getRepaymentAmountExpected())
//                    .description("FAILED TO GET RESPONSE")
//                    .build();
//
//            repaymentAttemptsRepository.save(attempts);
//
//            throw new ApplicationException("Subscription charge api with no response", HttpStatus.INTERNAL_SERVER_ERROR);
//        }
//        else if (!response.getMessage().equalsIgnoreCase("Subscription charge initialized")) {
//
//            RepaymentAttempts attempts = RepaymentAttempts.builder()
//                    .loanId(repaymentSchedule.getLoanId())
//                    .repaymentScheduleId(repaymentSchedule.getId())
//                    .paymentId(merchantTrxId)
//                    .repaymentDateAttempt(today)
//                    .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
//                    .status(RepaymentAttemptStatus.FAILED)
//                    .cfPaymentId(null)
//                    .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
//                    .paymentType("CHARGE")
//                    .amount(repaymentSchedule.getRepaymentAmountExpected())
//                    .description("old flow")
//                    .build();
//
//            repaymentAttemptsRepository.save(attempts);
//
//            throw new ApplicationException("Subscription charge not initiated", HttpStatus.INTERNAL_SERVER_ERROR);
//        }
//
//
//        RepaymentAttempts attempts = RepaymentAttempts.builder()
//                .loanId(repaymentSchedule.getLoanId())
//                .repaymentScheduleId(repaymentSchedule.getId())
//                .paymentId(merchantTrxId)
//                .repaymentDateAttempt(today)
//                .scheduledOn(repaymentSchedule.getUpdatedDateExpected())
//                .status(RepaymentAttemptStatus.INITIATED)
//                .cfPaymentId(String.valueOf(response.getPayment().getPaymentId()))
//                .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
//                .paymentType("CHARGE")
//                .amount(repaymentSchedule.getRepaymentAmountExpected())
//                .description(null)
//                .build();
//
//        repaymentAttemptsRepository.save(attempts);
//
//        repaymentSchedule.setStatus(RepaymentStatus.INITIATED.name());
//        repaymentSchedule.setCashFreePaymentId(String.valueOf(String.valueOf(response.getPayment().getPaymentId())));
//        repaymentSchedule.setCashFreeMerchantTrxId(merchantTrxId);
//        repaymentScheduleRepository.save(repaymentSchedule);
//    }
}
