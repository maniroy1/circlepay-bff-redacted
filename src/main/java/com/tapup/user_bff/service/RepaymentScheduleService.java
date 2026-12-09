package com.tapup.user_bff.service;

import com.tapup.user_bff.app_enum.*;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.repayments.TotalRepaymentDto;
import com.tapup.user_bff.dto.request.*;
import com.tapup.user_bff.dto.response.PaymentSendOtpRequest;
import com.tapup.user_bff.dto.response.PaymentVerifyOtpResponse;
import com.tapup.user_bff.dto.response.SendOtpResponse;
import com.tapup.user_bff.dto.response.VerifyOtpResponse;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.repository.OtpActionRepository;
import com.tapup.user_bff.repository.RepaymentScheduleRepository;
import com.tapup.user_bff.repository.RepaymentAttemptsRepository;
import com.tapup.user_bff.repository.LoansRepository;
import com.tapup.user_bff.repository.ScheduleUpdateTrackerRepository;
import com.tapup.user_bff.repository.custom.CustomRepository;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class RepaymentScheduleService extends CustomRepository<RepaymentSchedule> {

    private RepaymentScheduleRepository repaymentScheduleRepository;
    private RepaymentAttemptsRepository repaymentAttemptsRepository;
    private LoansRepository loansRepository;
    private final SmsService smsService;
    private final OtpActionRepository otpActionRepository;
    private final ScheduleUpdateTrackerRepository scheduleUpdateTrackerRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private HttpSession session;

    @Autowired
    public RepaymentScheduleService(RepaymentScheduleRepository repaymentScheduleRepository,
                                  RepaymentAttemptsRepository repaymentAttemptsRepository,
                                  LoansRepository loansRepository, SmsService smsService, OtpActionRepository otpActionRepository,
                                  ScheduleUpdateTrackerRepository scheduleUpdateTrackerRepository) {
        this.repaymentScheduleRepository = repaymentScheduleRepository;
        this.repaymentAttemptsRepository = repaymentAttemptsRepository;
        this.loansRepository = loansRepository;
        this.smsService = smsService;
        this.otpActionRepository = otpActionRepository;
        this.scheduleUpdateTrackerRepository = scheduleUpdateTrackerRepository;
    }

    public Iterable<RepaymentSchedule> createRepaymentSchedule(Long loanId, ScheduleRequest request, PartnerEnum partner) {

        List<RepaymentSchedule> repaymentSchedules = new ArrayList<>();
        int installmentCounter = 1;
        for (SchedulePaymentDto dto : request.getSchedulePaymentDtos()) {
            RepaymentSchedule schedule = RepaymentSchedule.builder()
                    .loanId(loanId)
                    .repaymentAmountExpected(BigDecimal.valueOf(dto.getAmount()))
                    .maxAmountToBePaid(BigDecimal.valueOf(dto.getAmount()))
                    .repaymentDateExpected(dto.getPaymentDate())
                    .updatedDateExpected(dto.getPaymentDate())
                    .repaymentAmountPaid(null)
                    .repaymentDatePaid(null)
                    .installmentNumber(installmentCounter++)
                    .status(RepaymentStatus.INITIALIZED.name())
                    .lenderFee(BigDecimal.ZERO)
                    .borrowerFee(BigDecimal.ZERO)
                    .interestFee(BigDecimal.ZERO)
                    .adminFee(BigDecimal.ZERO)
                    .discount(BigDecimal.ZERO)
                    .lateFee(BigDecimal.ZERO)
                    .retryCount(-1)                     // first repaymentrequest will make it 0 and then 1.2...
                    .partner(partner.name())
                    .isTokenPayment(dto.getIsTokenPayment())
                    .build();
            repaymentSchedules.add(schedule);
        }
        return repaymentScheduleRepository.saveAll(repaymentSchedules);
    }


    public RepaymentSchedule createReceiveRepaymentSchedule(Long loanId, SchedulePaymentDto request, Integer installmentCounter, RepaymentStatus status, PartnerEnum partner, Long societyFlatId) {

        RepaymentSchedule schedule = RepaymentSchedule.builder()
                .loanId(loanId)
                .repaymentAmountExpected(BigDecimal.valueOf(request.getAmount()))
                .maxAmountToBePaid(BigDecimal.valueOf(request.getAmount()))
                .repaymentDateExpected(request.getPaymentDate())
                .updatedDateExpected(request.getUpdatedPaymentDate())
                .repaymentAmountPaid(null)
                .repaymentDatePaid(null)
                .installmentNumber(installmentCounter)
                .status(status.name())
                .lenderFee(BigDecimal.ZERO)
                .borrowerFee(BigDecimal.ZERO)
                .interestFee(BigDecimal.ZERO)
                .adminFee(BigDecimal.ZERO)
                .discount(BigDecimal.valueOf(request.getDiscountAmount()))
                .lateFee(BigDecimal.ZERO)
                .retryCount(-1)                     // first repaymentrequest will make it 0 and then 1.2...
                .partner(partner.name())
                .createNextRepayment(request.getCreateNextPayment())
                .societyFlatId(societyFlatId)
                .isTokenPayment(request.getIsTokenPayment())
                .build();
        return repaymentScheduleRepository.save(schedule);
    }

    public BigDecimal aggregatePendingPayAmount(List<Long> ids, List<String> status) {
        return repaymentScheduleRepository.aggregatePayByIdAndStatuses(ids, status);
    }

    public BigDecimal aggregatePendingReceiveAmount(List<Long> ids, List<String> status) {
        return repaymentScheduleRepository.aggregateReceiveByIdAndStatuses(ids, status);
    }

    public List<RepaymentSchedule> getRepaymentsByLoanId(Long loanId) {
        return repaymentScheduleRepository.findByLoanId(loanId);
    }

    public RepaymentSchedule saveRepaymentScheduleObj(RepaymentSchedule repaymentSchedule) {
        return repaymentScheduleRepository.save(repaymentSchedule);
    }


    public Optional<RepaymentSchedule> findByCfMerchantTrxId(String merchantTrxId) {
        return repaymentScheduleRepository.findByCashFreeMerchantTrxId(merchantTrxId);
    }

    public Page<RepaymentSchedule> findByDateAndLoanId(LocalDate date, Long loanId, Pageable pageable) {
        return repaymentScheduleRepository.findByDateAndLoanId(date, loanId, pageable);
    }

    public Page<RepaymentSchedule> findByDate(LocalDate date, Pageable pageable) {
        return repaymentScheduleRepository.findByDate(date, pageable);
    }

    public Optional<RepaymentSchedule> findByDecentroPresentationId(String decentroPresentationId) {
        return repaymentScheduleRepository.findByDecentroPresentationId(decentroPresentationId);
    }

    public Optional<RepaymentSchedule> findByDecentroReferenceId(String decentroReferenceId) {
        return repaymentScheduleRepository.findByDecentroReferenceId(decentroReferenceId);
    }

    public Optional<RepaymentSchedule> findById(Long id) {
        return repaymentScheduleRepository.findById(id);
    }

    public Page<RepaymentSchedule> findByLoanId(Long loanId, Pageable pageable) {
        return repaymentScheduleRepository.findByLoanId(loanId, pageable);
    }

    public Page<RepaymentSchedule> findRepaymentSchedulesByDynamicFilter(
            Map<String, Object> params,
            Pageable pageable) {
        Specification<RepaymentSchedule> spec = dynamicFilter(params, RepaymentSchedule.class);
        return repaymentScheduleRepository.findAll(spec, pageable);
    }

    public Optional<RepaymentSchedule> findLatestPaidRepaymentSchedule(Long loanId, String status) {
        Pageable pageable = PageRequest.of(0, 1); // Fetch only 1 latest entry
        List<RepaymentSchedule> schedules = repaymentScheduleRepository.findLatestByLoanIdAndStatus(loanId, status, pageable);
        return schedules.isEmpty() ? Optional.empty() : Optional.of(schedules.get(0));

    }

    public Optional<RepaymentSchedule> findLatestNonActiveRepaymentSchedule(Long loanId, List<String> status) {
        Pageable pageable = PageRequest.of(0, 1); // Fetch only 1 latest entry
        List<RepaymentSchedule> schedules = repaymentScheduleRepository.findByLoanIdAndStatusIn(loanId, status, pageable);
        return schedules.isEmpty() ? Optional.empty() : Optional.of(schedules.get(0));

    }

    @Transactional
    public RepaymentSchedule updateSchedule(UpdateScheduleRequest request, Long actorId) throws ApplicationException {
        log.info("Updating schedule for repaymentScheduleId: {} to date: {} and amount: {} by user: {}",
                request.getRepaymentScheduleId(), request.getScheduleOn(), request.getUpdatedAmount(), actorId);

        Optional<RepaymentSchedule> scheduleOptional = repaymentScheduleRepository.findById(request.getRepaymentScheduleId());
        if (scheduleOptional.isEmpty()) {
            throw new ApplicationException("RepaymentSchedule not found with ID: " + request.getRepaymentScheduleId(), HttpStatus.NOT_FOUND);
        }

        RepaymentSchedule repaymentSchedule = scheduleOptional.get();
        Loans loanObj = loansRepository.findById(repaymentSchedule.getLoanId()).get();

        // Capture old values before update for tracking
        BigDecimal oldAmount = repaymentSchedule.getRepaymentAmountExpected();
        LocalDate oldDate = repaymentSchedule.getUpdatedDateExpected();

        if (request.getScheduleOn() == null ) {
            throw new ApplicationException("Schedule date cannot be empty. Please select a future date.", HttpStatus.BAD_REQUEST);
        }

        // Validation 1: New date cannot be today's date
        LocalDate today = LocalDate.now();
        if (request.getScheduleOn() != null && request.getScheduleOn().equals(today)) {
            throw new ApplicationException("Schedule date cannot be today's date. Please select a future date.", HttpStatus.BAD_REQUEST);
        }

        // Validation 2: Check if no actual changes are being made
        boolean dateUnchanged = request.getScheduleOn().equals(oldDate);
        boolean amountUnchanged = (request.getUpdatedAmount() == null ||
                                   BigDecimal.valueOf(request.getUpdatedAmount()).compareTo(oldAmount) == 0);

        if (dateUnchanged && amountUnchanged) {
            throw new ApplicationException("No changes detected. Both date and amount are same as current values.", HttpStatus.BAD_REQUEST);
        }

        // Check if there are any INITIATED RepaymentAttempts for this repaymentScheduleId
        List<RepaymentAttempts> initiatedAttempts = repaymentAttemptsRepository.findByRepaymentScheduleIdAndStatus(request.getRepaymentScheduleId(), RepaymentAttemptStatus.INITIATED.name());
        if (!initiatedAttempts.isEmpty()) {
            log.info("Found {} INITIATED RepaymentAttempts for repaymentScheduleId: {}, setting them to CANCELLED",
                    initiatedAttempts.size(), request.getRepaymentScheduleId());

            // Set all initiated attempts to cancelled and save them
            for (RepaymentAttempts attempt : initiatedAttempts) {
                attempt.setStatus(RepaymentAttemptStatus.CANCELLED.name());
                attempt.setRemarks("Schedule date was changed to " + request.getScheduleOn() + " amount was changed to " + request.getUpdatedAmount());
                repaymentAttemptsRepository.save(attempt);
                log.info("Set RepaymentAttempt ID: {} to CANCELLED", attempt.getId());
            }
        } else {
            List<RepaymentAttempts> presentedAttempts = repaymentAttemptsRepository.findByRepaymentScheduleIdAndStatus(request.getRepaymentScheduleId(), RepaymentAttemptStatus.PRESENTED.name());
            if (!presentedAttempts.isEmpty()) {
                throw new ApplicationException("Payment Request is already sent to Bank ", HttpStatus.NOT_FOUND);
            }
        }

        repaymentSchedule.setUpdatedDateExpected(request.getScheduleOn());
        boolean amountUpdated = false;

        if(request.getUpdatedAmount() != null) {
            BigDecimal updatedAmount = BigDecimal.valueOf(request.getUpdatedAmount());
            if (repaymentSchedule.getMaxAmountToBePaid() != null &&
                    updatedAmount.compareTo(repaymentSchedule.getMaxAmountToBePaid()) > 0) {
                throw new ApplicationException("Amount cannot exceed maximum allowed amount of " +
                        repaymentSchedule.getMaxAmountToBePaid(), HttpStatus.BAD_REQUEST);
            }
        }


        if(request.getUpdatedAmount() != null &&
           !BigDecimal.valueOf(request.getUpdatedAmount()).equals(repaymentSchedule.getRepaymentAmountExpected())) {
            BigDecimal newAmount = BigDecimal.valueOf(request.getUpdatedAmount());
            repaymentSchedule.setRepaymentAmountExpected(newAmount);
            amountUpdated = true;
        }
        repaymentSchedule.setStatus(RepaymentStatus.ACTIVE.name());
        RepaymentSchedule updatedSchedule = repaymentScheduleRepository.save(repaymentSchedule);

        // Create schedule update tracker entry
        BigDecimal newAmount = updatedSchedule.getRepaymentAmountExpected();
        LocalDate newDate = updatedSchedule.getUpdatedDateExpected();

        ScheduleUpdateTracker tracker = ScheduleUpdateTracker.builder()
                .loanId(updatedSchedule.getLoanId())
                .repaymentScheduleId(updatedSchedule.getId())
                .oldAmount(oldAmount)
                .newAmount(newAmount)
                .oldDate(oldDate)
                .newDate(newDate)
                .actorId(actorId)
                .remarks(String.format("Schedule updated: Date %s -> %s, Amount %s -> %s",
                        oldDate, newDate, oldAmount, newAmount))
                .build();

        scheduleUpdateTrackerRepository.save(tracker);
        log.info("Created ScheduleUpdateTracker entry for repaymentScheduleId: {} by actor: {}",
                updatedSchedule.getId(), actorId);
        
        Long loanId = repaymentSchedule.getLoanId();
        List<RepaymentSchedule> allSchedules = repaymentScheduleRepository.findByLoanId(loanId);
        
        // If amount was updated, recalculate loan amount and daily payment amount
        if (amountUpdated) {
            BigDecimal totalExpectedAmount = allSchedules.stream()
                    .filter(schedule -> schedule.getIsTokenPayment() == null || !schedule.getIsTokenPayment())
                    .map(RepaymentSchedule::getRepaymentAmountExpected)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            log.info("Recalculating loan amounts for loanId: {}. Total expected amount: {}", loanId, totalExpectedAmount);
            
            Optional<Loans> loanOptional = loansRepository.findById(loanId);
            if (loanOptional.isPresent()) {
                Loans loan = loanOptional.get();
                loan.setLoanAmount(totalExpectedAmount);
                
                // Calculate daily payment amount (total / number of schedules)
                if (!allSchedules.isEmpty()) {
                    BigDecimal dailyPayAmount = totalExpectedAmount.divide(BigDecimal.valueOf(allSchedules.size()), 2, RoundingMode.HALF_UP);
                    loan.setDailyPayAmount(dailyPayAmount);
                    log.info("Updated loan amounts - loanAmount: {}, dailyPayAmount: {}", totalExpectedAmount, dailyPayAmount);
                }
                
                loansRepository.save(loan);
            }
        }
        
        // Check if all repayment schedules for this loan are no longer FAILED
        boolean hasFailedSchedules = allSchedules.stream()
                .anyMatch(schedule -> RepaymentStatus.FAILED.name().equals(schedule.getStatus()));
        
        if (!hasFailedSchedules) {
            Optional<Loans> loanOptional = loansRepository.findById(loanId);
            if (loanOptional.isPresent()) {
                Loans loan = loanOptional.get();
                loan.setStatus(LoanStatus.ACTIVE.name());
                loansRepository.save(loan);
                log.info("Updated loan status to ACTIVE for loanId: {}", loanId);
            }
        }

        // Fetch the nearest ACTIVE repayment schedule
        Optional<RepaymentSchedule> nearestSchedule = findNearestActiveSchedule(loanId);
        LocalDate dueDate = nearestSchedule.map(RepaymentSchedule::getUpdatedDateExpected).orElse(null);
        loanObj.setDueDate(dueDate);
        loansRepository.save(loanObj);

        
        log.info("Successfully updated schedule for repaymentScheduleId: {}", request.getRepaymentScheduleId());
        return updatedSchedule;
    }

    public Optional<RepaymentSchedule> findNearestActiveSchedule(Long loanId) {
        Pageable pageable = PageRequest.of(0, 1); // Fetch only 1 entry
        List<RepaymentSchedule> schedules = repaymentScheduleRepository.findNearestActiveSchedule(loanId, LocalDate.now(), pageable);
        return schedules.isEmpty() ? Optional.empty() : Optional.of(schedules.get(0));
    }


    public SendOtpResponse sendOtp(PaymentSendOtpRequest request) throws ApplicationException {
        log.info("AuthService sendOtp - phoneNumber: {}", request.getPhoneNumber());

        // Generate OTP
        Random random = new Random();
        String otp = String.format("%04d", random.nextInt(10000));

        if(request.getPhoneNumber().equalsIgnoreCase("0000000001")) {
            SendOtpResponse response = new SendOtpResponse();
            response.setPhoneNumber(request.getPhoneNumber());
            response.setIsSuccess(Boolean.TRUE);
            return response;
        }
        // Use SmsService to send OTP
        boolean smsSuccess = smsService.otpSms(request.getPhoneNumber(), otp);

        // Prepare response
        SendOtpResponse response = new SendOtpResponse();
        response.setPhoneNumber(request.getPhoneNumber());

        if (smsSuccess) {
            saveOtpAction(OtpActionEnum.TRANSACTION_OTP_SENT_SUCCESS, otp, request.getPhoneNumber(), null);
            response.setIsSuccess(Boolean.TRUE);

            // Store OTP in Redis for verification
            redisTemplate.opsForValue().set(request.getAction() + request.getPhoneNumber(), otp);
            redisTemplate.expire(request.getPhoneNumber(), 120, TimeUnit.SECONDS);
        } else {
            saveOtpAction(OtpActionEnum.TRANSACTION_OTP_SENT_FAILED, otp, request.getPhoneNumber(), null);
            response.setIsSuccess(Boolean.FALSE);
        }

        return response;
    }


    public PaymentVerifyOtpResponse verifyOtp(VerifyOtpRequest request) throws ApplicationException {

        log.info("verify otp session user id : {} ", session.getAttribute("id"));

        if(StringUtils.isEmpty(request.getOtp()))
            throw new ApplicationException("Bad Request : Blank OTP", HttpStatus.BAD_REQUEST);

        if(StringUtils.isEmpty(request.getPhoneNumber()))
            throw new ApplicationException("Bad Request : Blank Phone Number", HttpStatus.BAD_REQUEST);

        PaymentVerifyOtpResponse response = new PaymentVerifyOtpResponse();

        // handle test Payment verify otp flow start
        if(request.getPhoneNumber().equals("0000000001")) {
            if(request.getOtp().equals("REDACTED_OTP")) {
                response.setIsSuccess(Boolean.TRUE);
                saveOtpAction(OtpActionEnum.TRANSACTION_OTP_SENT_SUCCESS, request.getOtp(), request.getPhoneNumber(), null);
                return response;
            } else {
                response.setIsSuccess(Boolean.FALSE);
                saveOtpAction(OtpActionEnum.TRANSACTION_OTP_VERIFY_FAILED, request.getOtp(), request.getPhoneNumber(), null);
            }
        }

        Object otpObj = redisTemplate.opsForValue().get(request.getAction() + request.getPhoneNumber());
        if(otpObj == null) {
            saveOtpAction(OtpActionEnum.TRANSACTION_OTP_VERIFY_FAILED, request.getOtp(), request.getPhoneNumber(), null);
            response.setIsSuccess(Boolean.FALSE);
        } else {

            String otp = (String) otpObj;
            log.info("otp : {} ", otp);

            if(StringUtils.isEmpty(otp) || !otp.equalsIgnoreCase(request.getOtp())) {
                response.setIsSuccess(Boolean.FALSE);
                saveOtpAction(OtpActionEnum.TRANSACTION_OTP_VERIFY_FAILED, otp, request.getPhoneNumber(), null);
            } else {
                response.setIsSuccess(Boolean.TRUE);
                saveOtpAction(OtpActionEnum.TRANSACTION_OTP_VERIFY_SUCCESS, otp, request.getPhoneNumber(), null);
            }
        }
        return response;
    }

    public void saveOtpAction(OtpActionEnum otpActionEnum, String otp, String phoneNumber, String email) {
        OtpAction otpAction = OtpAction.builder()
                .otp(otp)
                .phoneNumber(phoneNumber)
                .otpActionEnum(otpActionEnum)
                .email(email)
                .build();
        otpActionRepository.save(otpAction);
    }

}
