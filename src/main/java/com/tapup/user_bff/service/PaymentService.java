package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.app_enum.ProgramType;
import com.tapup.user_bff.app_enum.RepaymentAttemptStatus;
import com.tapup.user_bff.app_enum.RepaymentStatus;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CreateAuthNewRequest;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CreateAuthNachRequest;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NachAuthResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewLinkAuthResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewQRAuthResponse;
import com.tapup.user_bff.dto.request.NachConnectRequest;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.dto.request.ScheduleRequest;
import com.tapup.user_bff.dto.response.GetUserDetailsResponse;
import com.tapup.user_bff.dto.response.ScheduleResponse;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.model.mongo.PlanDetails;
import com.tapup.user_bff.model.mongo.SubscriptionDetails;
import com.tapup.user_bff.model.program.PartnerProgramMaster;
import com.tapup.user_bff.repository.InstallmentDiscountRepository;
import com.tapup.user_bff.repository.LenderInvoiceRepository;
import com.tapup.user_bff.repository.RepaymentAttemptsRepository;
import com.tapup.user_bff.repository.SocietyDetailsRepository;
import com.tapup.user_bff.repository.SocietyFlatsRepository;
import com.tapup.user_bff.security.security_enum.UserRole;
import com.tapup.user_bff.utils.DateUtils;
import com.tapup.user_bff.utils.DiscountUtils;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

import static com.tapup.user_bff.constants.ApplicationConstant.*;

@Slf4j
@Service
public class PaymentService {

    private final UserService userService;

    private final PlanDetailsService planDetailsService;
    private final SubscriptionDetailsService subscriptionDetailsService;

    private final LineOfCreditService lineOfCreditService;
    private final LoanService loanService;
    private final RepaymentScheduleService repaymentScheduleService;
    private final PartnerProgramMasterService partnerProgramMasterService;
    private final UserBonusService userBonusService;

    private RepaymentAttemptsRepository repaymentAttemptsRepository;

    private final InstallmentDiscountRepository installmentDiscountRepository;
    private final LenderInvoiceRepository lenderInvoiceRepository;
    private final SocietyDetailsRepository societyDetailsRepository;
    private final SocietyFlatsRepository societyFlatsRepository;
    private final UtilityBillService utilityBillService;
    private final S3Service s3Service;
    private final BillParserService billParserService;

    @Autowired
    private HttpSession session;

    private final HttpService httpService;

    private DateUtils dateUtils;

    private DiscountUtils discountUtils;

    @Value("${cashfree.subscriptioncharge.new.url}")
    private String cashFreeSubscriptionChargeNewUrl;

    @Value("${cashfree.client.id}")
    private String cashFreeClientId;

    @Value("${cashfree.client.secret}")
    private String cashFreeClientSecret;

    @Value("${enable.partner}")
    private String enabledPartner;

    @Autowired
    public PaymentService(UserService userService,
                          PlanDetailsService planDetailsService, SubscriptionDetailsService subscriptionDetailsService,
                          LineOfCreditService lineOfCreditService, LoanService loanService,
                          RepaymentScheduleService repaymentScheduleService, PartnerProgramMasterService partnerProgramMasterService,
                          UserBonusService userBonusService, HttpService httpService,
                          RepaymentAttemptsRepository repaymentAttemptsRepository, InstallmentDiscountRepository installmentDiscountRepository,
                          LenderInvoiceRepository lenderInvoiceRepository, DateUtils dateUtils, DiscountUtils discountUtils,
                          SocietyDetailsRepository societyDetailsRepository, SocietyFlatsRepository societyFlatsRepository,
                          UtilityBillService utilityBillService, S3Service s3Service, BillParserService billParserService) {
        this.userService = userService;
        this.planDetailsService = planDetailsService;
        this.subscriptionDetailsService = subscriptionDetailsService;
        this.lineOfCreditService = lineOfCreditService;
        this.loanService = loanService;
        this.repaymentScheduleService = repaymentScheduleService;
        this.partnerProgramMasterService = partnerProgramMasterService;
        this.userBonusService = userBonusService;
        this.httpService = httpService;
        this.repaymentAttemptsRepository = repaymentAttemptsRepository;
        this.installmentDiscountRepository = installmentDiscountRepository;
        this.lenderInvoiceRepository = lenderInvoiceRepository;
        this.dateUtils = dateUtils;
        this.discountUtils = discountUtils;
        this.societyDetailsRepository = societyDetailsRepository;
        this.societyFlatsRepository = societyFlatsRepository;
        this.utilityBillService = utilityBillService;
        this.s3Service = s3Service;
        this.billParserService = billParserService;
    }

    public ScheduleResponse initiateSchedule(ScheduleRequest request) throws ApplicationException, ParseException {
        ScheduleResponse response = new ScheduleResponse();

        log.info("PaymentService initiateSchedule request : {} ", request);

        Long borrowerId = (Long) session.getAttribute("id");
        User borrower = userService.findById(borrowerId);

        if(borrower == null)
            throw new ApplicationException("Borrower user not found", HttpStatus.BAD_REQUEST);

        User lender = userService.findByPhoneNumber(request.getPhoneNumber());
        if(lender == null)
            throw new ApplicationException("Lender user not found", HttpStatus.BAD_REQUEST);

        User lenderOwner = null;
        if(lender.getOwnerId() != null)
            lenderOwner = userService.findById(lender.getOwnerId());


        PlanDetails planDetails = planDetailsService.createCashfreePlan(request);

        SubscriptionDetails subscriptionDetails = subscriptionDetailsService.createCashfreeSubscription(request, lender, borrower, planDetails.getPlanId());
        response.setAuthLink(subscriptionDetails.getAuthLink());

        LineOfCredit lineOfCredit = lineOfCreditService.createLineOfCredit(lender.getId(), borrower.getId(), request.getEmail());
        response.setLocId(lineOfCredit.getId());

        Loans loans = loanService.createLoan(request, lender.getId(), borrowerId, lineOfCredit.getId(), planDetails, subscriptionDetails, PartnerEnum.CASHFREE, lender, lenderOwner, borrower);
        Iterable<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.createRepaymentSchedule(loans.getId(), request, PartnerEnum.CASHFREE);
        response.setLoanId(loans.getId());

        return response;

    }



    public ScheduleResponse initiateNewSchedule(ScheduleRequest request) throws ApplicationException, ParseException, JsonProcessingException {
        ScheduleResponse response = new ScheduleResponse();
        ObjectMapper objectMapper = new ObjectMapper();

        log.info("PaymentService initiateNewSchedule request : {} ", request);

        Long borrowerId = (Long) session.getAttribute("id");
        User borrower = userService.findById(borrowerId);

        if(borrower == null)
            throw new ApplicationException("Borrower user not found", HttpStatus.BAD_REQUEST);

        User lender = userService.findByPhoneNumber(request.getPhoneNumber());

        if(lender == null)
            throw new ApplicationException("Lender user not found", HttpStatus.BAD_REQUEST);

        if(lender.getId().equals(borrower.getId()))
            throw new ApplicationException("Not allowed to transact with own.", HttpStatus.BAD_REQUEST);

        User lenderOwner = null;
        if(lender.getOwnerId() != null)
            lenderOwner = userService.findById(lender.getOwnerId());

        PlanDetails planDetails = planDetailsService.createCashfreeNewPlan(request, Boolean.FALSE);

        SubscriptionDetails subscriptionDetails = subscriptionDetailsService.createCashfreeNewSubscription(request, lender, borrower, planDetails.getPlanId(), false);
        response.setAuthLink(subscriptionDetails.getAuthLink());

        LineOfCredit lineOfCredit = lineOfCreditService.createLineOfCredit(lender.getId(), borrower.getId(), request.getEmail());
        response.setLocId(lineOfCredit.getId());

        Loans loans = loanService.createLoan(request, lender.getId(), borrowerId, lineOfCredit.getId(), planDetails, subscriptionDetails, PartnerEnum.CASHFREE, lender, lenderOwner, borrower);

        Iterable<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.createRepaymentSchedule(loans.getId(), request, PartnerEnum.CASHFREE);
        response.setLoanId(loans.getId());
        response.setPartner(loans.getPartner().name());


        // Auth flow
        String merchantTrxId = UUID.randomUUID().toString();
        LocalDate today = LocalDate.now();

        if(request.getRequestType().equals("qrcode")) {

            CreateAuthNewRequest.PaymentMethod.Upi qrCodeupi = new CreateAuthNewRequest.PaymentMethod.Upi();
            qrCodeupi.setChannel("qrcode");

            CreateAuthNewRequest.PaymentMethod paymentMethod = new CreateAuthNewRequest.PaymentMethod();
            paymentMethod.setUpi(qrCodeupi);

            CreateAuthNewRequest qrAuthNewRequest = CreateAuthNewRequest.builder()
                    .paymentMethod(paymentMethod)
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .paymentId(merchantTrxId)
                    .paymentType("AUTH")
                    .paymentRemarks("Subscription auth request")
                    .subscriptionSessionId(subscriptionDetails.getSubscriptionSessionId())
                    .build();

            // Log linkAuthRequest as JSON
            try {
                ObjectMapper mapper = new ObjectMapper();
                String qrAuthRequestJson = mapper.writeValueAsString(qrAuthNewRequest);
                log.info("CashFree Link Auth Request JSON: {}", qrAuthRequestJson);
            } catch (JsonProcessingException e) {
                log.info("CashFree Link Auth Request: {}", qrAuthNewRequest);
            }

            String url = cashFreeSubscriptionChargeNewUrl;

            Headers.Builder builder = new Headers.Builder();
            builder.add("x-api-version", "2023-08-01");
            builder.add("X-Client-Id", cashFreeClientId);
            builder.add("X-Client-Secret", cashFreeClientSecret);
            builder.add("content-type","application/json");
            builder.add("x-request-id",  UUID.randomUUID().toString());
            builder.add("x-idempotency-key",  UUID.randomUUID().toString());
            Headers headers = builder.build();


            NewQRAuthResponse qrAuthResponse =  httpService.executePost(url, headers,
                    qrAuthNewRequest, new TypeReference<>() {
                    });

            if(qrAuthResponse == null || StringUtils.isEmpty(qrAuthResponse.getPaymentStatus()) )
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);


            RepaymentAttempts attempts = RepaymentAttempts.builder()
                    .loanId(loans.getId())
                    .repaymentScheduleId(null)
                    .paymentId(merchantTrxId)
                    .repaymentDateAttempt(today)
                    .scheduledOn(today)
                    .status(RepaymentAttemptStatus.INITIATED.name())
                    .cfPaymentId(qrAuthResponse.getCfPaymentId())
                    .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
                    .paymentType("AUTH")
                    .amount(BigDecimal.ONE)
                    .discount(BigDecimal.ZERO)
                    .description(null)
                    .partner(PartnerEnum.CASHFREE.name())
                    .build();

            repaymentAttemptsRepository.save(attempts);

            response.setQrDetails(qrAuthResponse.getData());

            String data = objectMapper.writeValueAsString(qrAuthResponse.getData());
            loans.setQrAuthData(data);
            loanService.saveLoansObj(loans);

        }

        else if(request.getRequestType().equals("link")) {

            CreateAuthNewRequest.PaymentMethod.Upi upi = new CreateAuthNewRequest.PaymentMethod.Upi();
            upi.setChannel("link");

            CreateAuthNewRequest.PaymentMethod paymentMethod = new CreateAuthNewRequest.PaymentMethod();
            paymentMethod.setUpi(upi);

            CreateAuthNewRequest linkAuthRequest = CreateAuthNewRequest.builder()
                    .paymentMethod(paymentMethod)
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .paymentId(merchantTrxId)
                    .paymentType("AUTH")
                    .paymentRemarks("Subscription auth request")
                    .subscriptionSessionId(subscriptionDetails.getSubscriptionSessionId())
                    .build();

            // Log linkAuthRequest as JSON
            try {
                ObjectMapper mapper = new ObjectMapper();
                String linkAuthRequestJson = mapper.writeValueAsString(linkAuthRequest);
                log.info("CashFree Link Auth Request JSON: {}", linkAuthRequestJson);
            } catch (JsonProcessingException e) {
                log.info("CashFree Link Auth Request: {}", linkAuthRequest);
            }

            String url = cashFreeSubscriptionChargeNewUrl;

            Headers.Builder builder = new Headers.Builder();
            builder.add("x-api-version", "2023-08-01");
            builder.add("X-Client-Id", cashFreeClientId);
            builder.add("X-Client-Secret", cashFreeClientSecret);
            builder.add("content-type","application/json");
            builder.add("x-request-id",  UUID.randomUUID().toString());
            builder.add("x-idempotency-key",  UUID.randomUUID().toString());
            Headers headers = builder.build();


            NewLinkAuthResponse newLinkAuthResponse =  httpService.executePost(url, headers,
                    linkAuthRequest, new TypeReference<>() {
                    });

            if(newLinkAuthResponse == null || StringUtils.isEmpty(newLinkAuthResponse.getPaymentStatus()) )
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);

            // To add link data in auth payment

            RepaymentAttempts attempts = RepaymentAttempts.builder()
                    .loanId(loans.getId())
                    .repaymentScheduleId(null)
                    .paymentId(merchantTrxId)
                    .repaymentDateAttempt(today)
                    .scheduledOn(today)
                    .status(RepaymentAttemptStatus.INITIATED.name())
                    .cfPaymentId(newLinkAuthResponse.getCfPaymentId())
                    .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
                    .paymentType("AUTH")
                    .amount(BigDecimal.ONE)
                    .discount(BigDecimal.ZERO)
                    .partner(PartnerEnum.CASHFREE.name())
                    .description(null)
                    .build();

            repaymentAttemptsRepository.save(attempts);

            response.setLinkDetails(newLinkAuthResponse.getData());

            String data = objectMapper.writeValueAsString(newLinkAuthResponse.getData());
            loans.setLinkAuthData(data);
            loanService.saveLoansObj(loans);

        }

        return response;
    }

    public ScheduleResponse initiateQRRedirectSchedule(ScheduleRequest request) throws ApplicationException, ParseException, JsonProcessingException {
        User lenderResponse = userService.getBasicUserByQRReference(request.getQrCode());
        if(lenderResponse.getId().equals(111L) ) {
            throw new ApplicationException("QR not active", HttpStatus.BAD_REQUEST);
        }
        String partner = !StringUtils.isEmpty(request.getPartner()) ? request.getPartner() : enabledPartner;
        if(partner.equals(PartnerEnum.CASHFREE.name()))
            return initiateCashfreeReceiveSchedule(request, lenderResponse.getId(), "receive");
        else if(partner.equals(PartnerEnum.DECENTRO.name()))
            return initiateDecentroReceiveSchedule(request, lenderResponse.getId(), "receive", null);

        return null;
    }


    public ScheduleResponse initiateCashfreeReceiveSchedule(ScheduleRequest request, Long loggedInUserId, String action) throws ApplicationException, ParseException, JsonProcessingException {
        ScheduleResponse response = new ScheduleResponse();
        ObjectMapper objectMapper = new ObjectMapper();

        // setting is postpaid to true for now.. Because of bug in app
        request.setIsPostPaid(Boolean.TRUE);
        //request.setTenure("OneTime");

        log.info("PaymentService initiateReceiveSchedule request : {} ", request);

        User lender = null;
        User borrower = null;

        if(action.equalsIgnoreCase("receive"))
            lender = userService.findById(loggedInUserId);
        else if(action.equalsIgnoreCase("pay")) {
            borrower = userService.findById(loggedInUserId);
        }

        if(action.equalsIgnoreCase("receive")) {
            if (request.getIsBbpsPayment() == null || request.getIsBbpsPayment().equals(Boolean.FALSE))
                borrower = userService.findByPhoneNumber(request.getPhoneNumber());
            else
                borrower = userService.findByPhoneNumber(BBPS_SYSTEM_PHONE);

            if (borrower == null) {
                borrower = userService.createUser(request.getPhoneNumber(), null, null);
            }
        }

        else if(action.equalsIgnoreCase("pay")) {
            if (request.getIsBbpsPayment() == null || request.getIsBbpsPayment().equals(Boolean.FALSE))
                lender = userService.findByPhoneNumber(request.getPhoneNumber());
            else
                lender = userService.findByPhoneNumber(BBPS_SYSTEM_PHONE);

            if (lender == null) {
                lender = userService.createUser(request.getPhoneNumber(), null, null);
            }
        }

        if(lender == null)
            throw new ApplicationException("Lender user not found", HttpStatus.BAD_REQUEST);

        if(borrower == null)
            throw new ApplicationException("Borrower user not found", HttpStatus.BAD_REQUEST);

        if(lender.getId().equals(borrower.getId()))
            throw new ApplicationException("Not allowed to transact with own.", HttpStatus.BAD_REQUEST);

        User lenderOwner = null;
        if(lender.getOwnerId() != null)
            lenderOwner = userService.findById(lender.getOwnerId());

        PlanDetails planDetails = planDetailsService.createCashfreeNewPlan(request, Boolean.FALSE);

        SubscriptionDetails subscriptionDetails = subscriptionDetailsService.createCashfreeNewSubscription(request, lender, borrower, planDetails.getPlanId(), false);
        response.setAuthLink(subscriptionDetails.getAuthLink());

        LineOfCredit lineOfCredit = lineOfCreditService.createLineOfCredit(lender.getId(), borrower.getId(), request.getEmail());
        response.setLocId(lineOfCredit.getId());

        Loans loans = loanService.createLoanForReceive(request, lender.getId(), borrower.getId(), lineOfCredit.getId(), planDetails, subscriptionDetails, PartnerEnum.CASHFREE, lender, lenderOwner, borrower);
        response.setLoanId(loans.getId());
        response.setKey(loans.getKey());
        response.setPartner(loans.getPartner().name());

        List<InstallmentDiscount> installmentDiscounts = installmentDiscountRepository.findByLoanId(loans.getId());

        // default schedule creation will be 1 i.e. 1st schedule. in case there is discount applied then we create till last discount schedule
        // Ex: If in case of monthly discount, if last discount is applied on 8th installment, we create 8 schedules in total.
        int scheduleCreationCount = 1;

        Map<Integer, InstallmentDiscount> installmentDiscountMap = new HashMap<>();
        if(!CollectionUtils.isEmpty(installmentDiscounts)) {

            installmentDiscountMap = installmentDiscounts.stream()
                    .collect(Collectors.toMap(
                            InstallmentDiscount::getInstallmentNumber, // key: installmentNumber
                            installmentDiscount -> installmentDiscount // value: InstallmentDiscount object
                    ));

            for(InstallmentDiscount obj : installmentDiscounts) {
                if(obj.getInstallmentNumber() > scheduleCreationCount)
                    scheduleCreationCount = obj.getInstallmentNumber();
            }
        }

        Optional<SocietyDetails> societyDetailsOptional;
        SocietyDetails societyDetails = null;
        if(loans.getSocietyFlatId() != null) {
            societyDetailsOptional = societyDetailsRepository.findByAdminId(loans.getLenderId());
            if(societyDetailsOptional.isPresent())
                societyDetails = societyDetailsOptional.get();
        }

        List<SchedulePaymentDto> schedulePaymentDtos = new ArrayList<>();


        if(request.getIsPostPaid() == null || request.getIsPostPaid().equals(Boolean.TRUE) ) {
            Iterable<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.createRepaymentSchedule(loans.getId(), request, PartnerEnum.CASHFREE);
        }
        else if(request.getIsPostPaid().equals(Boolean.FALSE)) {
            SchedulePaymentDto schedulePaymentDto;
            LocalDate payDate = request.getStartDate();

            for(int i = 1 ; i <= scheduleCreationCount; i++) {

                Double authAmount = request.getAmount();
                Double discountAmount = 0D;
                LocalDate schedulePayDate = payDate;

                if(discountUtils.isMembershipDiscount(request.getDiscountCode()) || societyDetails != null ) {
                    if (installmentDiscountMap.get(i) != null) {
                        InstallmentDiscount obj = installmentDiscountMap.get(i);
                        discountAmount = obj.getDiscountAmount();
                        obj.setIsApplied(Boolean.TRUE);
                        installmentDiscountRepository.save(obj);
                    }
                } else if(discountUtils.isRecurringDiscount(request.getDiscountCode())) {
                    Double chargeAmount = request.getAmount().compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT : request.getAmount();
                    discountAmount = discountUtils.calculateDiscountedAmount(lender.getPhoneNumber(), request.getDiscountCode(), chargeAmount);
                }

                if(StringUtils.isNotEmpty(lender.getCategory()) && lender.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY) && loans.getSocietyFlatId() != null) {
                    LocalDate today = LocalDate.now();
                    if(!today.equals(schedulePayDate)) {
                        schedulePayDate = schedulePayDate.withDayOfMonth(1);
                    }
                }

                int currentHour = LocalDateTime.now().getHour();


                while (authAmount > 0) {
                    if (authAmount.compareTo(CHARGE_LIMIT) > 0) {
                        schedulePaymentDto = SchedulePaymentDto.builder()
                                .amount(CHARGE_LIMIT)
                                .paymentDate(schedulePayDate)
                                .updatedPaymentDate(schedulePayDate)
                                .discountAmount(discountAmount.compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT - 1 : discountAmount)
                                .build();
                    } else {
                        schedulePaymentDto = SchedulePaymentDto.builder()
                                .amount(authAmount)
                                .paymentDate(schedulePayDate)
                                .updatedPaymentDate(schedulePayDate)
                                .discountAmount(discountAmount)
                                .build();
                    }

                    authAmount = authAmount - CHARGE_LIMIT;

                    if(discountAmount.compareTo(CHARGE_LIMIT) > 0)
                        discountAmount = discountAmount - CHARGE_LIMIT;
                    else
                        discountAmount = 0D;

                    if(authAmount > 0) {
                        schedulePayDate = schedulePayDate.plusDays(1L);
                    }

                    schedulePaymentDtos.add(schedulePaymentDto);
                }

                payDate = schedulePayDate;
                payDate = dateUtils.nextScheduleDate(loans.getTenure(), payDate);
            }

            request.setSchedulePaymentDtos(schedulePaymentDtos);

            int i = 1;
            for (SchedulePaymentDto dto : request.getSchedulePaymentDtos()) {
                repaymentScheduleService.createReceiveRepaymentSchedule(loans.getId(), dto, i++, RepaymentStatus.INITIALIZED, PartnerEnum.CASHFREE, loans.getSocietyFlatId());
            }

//            Integer installmentCount = loans.getInstallmentCount() != null ? loans.getInstallmentCount() : scheduleCreationCount;
//            installmentCount++;
            loans.setInstallmentCount(scheduleCreationCount);
            loans = loanService.saveLoansObj(loans);

        }

        // Auth flow
        String merchantTrxId = UUID.randomUUID().toString();
        LocalDate today = LocalDate.now();

        if(request.getRequestType().equals("qrcode")) {

            CreateAuthNewRequest.PaymentMethod.Upi qrCodeupi = new CreateAuthNewRequest.PaymentMethod.Upi();
            qrCodeupi.setChannel("qrcode");

            CreateAuthNewRequest.PaymentMethod paymentMethod = new CreateAuthNewRequest.PaymentMethod();
            paymentMethod.setUpi(qrCodeupi);

            CreateAuthNewRequest qrAuthNewRequest = CreateAuthNewRequest.builder()
                    .paymentMethod(paymentMethod)
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .paymentId(merchantTrxId)
                    .paymentType("AUTH")
                    .paymentRemarks("Subscription auth request")
                    .subscriptionSessionId(subscriptionDetails.getSubscriptionSessionId())
                    .build();

            String url = cashFreeSubscriptionChargeNewUrl;

            Headers.Builder builder = new Headers.Builder();
            builder.add("x-api-version", "2023-08-01");
            builder.add("X-Client-Id", cashFreeClientId);
            builder.add("X-Client-Secret", cashFreeClientSecret);
            builder.add("content-type","application/json");
            builder.add("x-request-id",  UUID.randomUUID().toString());
            builder.add("x-idempotency-key",  UUID.randomUUID().toString());
            Headers headers = builder.build();

            NewQRAuthResponse qrAuthResponse =  httpService.executePost(url, headers,
                    qrAuthNewRequest, new TypeReference<>() {
                    });

            if(qrAuthResponse == null || StringUtils.isEmpty(qrAuthResponse.getPaymentStatus()) )
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);


            RepaymentAttempts attempts = RepaymentAttempts.builder()
                    .loanId(loans.getId())
                    .repaymentScheduleId(null)
                    .paymentId(merchantTrxId)
                    .repaymentDateAttempt(today)
                    .scheduledOn(today)
                    .status(RepaymentAttemptStatus.INITIATED.name())
                    .cfPaymentId(qrAuthResponse.getCfPaymentId())
                    .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
                    .paymentType("AUTH")
                    .amount(BigDecimal.ONE)
                    .discount(BigDecimal.ZERO)
                    .description(null)
                    .partner(PartnerEnum.CASHFREE.name())
                    .build();

            repaymentAttemptsRepository.save(attempts);

            response.setQrDetails(qrAuthResponse.getData());

            String data = objectMapper.writeValueAsString(qrAuthResponse.getData());
            loans.setQrAuthData(data);
            loanService.saveLoansObj(loans);

        }

        else if(request.getRequestType().equals("link")) {

            CreateAuthNewRequest.PaymentMethod.Upi upi = new CreateAuthNewRequest.PaymentMethod.Upi();
            upi.setChannel("link");

            CreateAuthNewRequest.PaymentMethod paymentMethod = new CreateAuthNewRequest.PaymentMethod();
            paymentMethod.setUpi(upi);

            CreateAuthNewRequest linkAuthRequest = CreateAuthNewRequest.builder()
                    .paymentMethod(paymentMethod)
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .paymentId(merchantTrxId)
                    .paymentType("AUTH")
                    .paymentRemarks("Subscription auth request")
                    .subscriptionSessionId(subscriptionDetails.getSubscriptionSessionId())
                    .build();

            // Log linkAuthRequest as JSON
            try {
                ObjectMapper mapper = new ObjectMapper();
                String linkAuthRequestJson = mapper.writeValueAsString(linkAuthRequest);
                log.info("CashFree Link Auth Request JSON: {}", linkAuthRequestJson);
            } catch (JsonProcessingException e) {
                log.info("CashFree Link Auth Request: {}", linkAuthRequest);
            }

            String url = cashFreeSubscriptionChargeNewUrl;

            Headers.Builder builder = new Headers.Builder();
            builder.add("x-api-version", "2023-08-01");
            builder.add("X-Client-Id", cashFreeClientId);
            builder.add("X-Client-Secret", cashFreeClientSecret);
            builder.add("content-type","application/json");
            builder.add("x-request-id",  UUID.randomUUID().toString());
            builder.add("x-idempotency-key",  UUID.randomUUID().toString());
            Headers headers = builder.build();


            NewLinkAuthResponse newLinkAuthResponse =  httpService.executePost(url, headers,
                    linkAuthRequest, new TypeReference<>() {
                    });

            if(newLinkAuthResponse == null || StringUtils.isEmpty(newLinkAuthResponse.getPaymentStatus()) )
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);

            // To add link data in auth payment

            RepaymentAttempts attempts = RepaymentAttempts.builder()
                    .loanId(loans.getId())
                    .repaymentScheduleId(null)
                    .paymentId(merchantTrxId)
                    .repaymentDateAttempt(today)
                    .scheduledOn(today)
                    .status(RepaymentAttemptStatus.INITIATED.name())
                    .cfPaymentId(newLinkAuthResponse.getCfPaymentId())
                    .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
                    .paymentType("AUTH")
                    .amount(BigDecimal.ONE)
                    .discount(BigDecimal.ZERO)
                    .description(null)
                    .partner(PartnerEnum.CASHFREE.name())
                    .build();

            repaymentAttemptsRepository.save(attempts);
            response.setLinkDetails(newLinkAuthResponse.getData());

            String data = objectMapper.writeValueAsString(newLinkAuthResponse.getData());
            loans.setLinkAuthData(data);
            loanService.saveLoansObj(loans);
        }

        return response;
    }

    public ScheduleResponse initiateCashfreeNachSchedule(ScheduleRequest request, User lender, User borrower, PartnerEnum partnerEnum ) throws ApplicationException, ParseException, JsonProcessingException {
        ScheduleResponse response = new ScheduleResponse();
        ObjectMapper objectMapper = new ObjectMapper();

        User lenderOwner = null;
        if(lender.getOwnerId() != null)
            lenderOwner = userService.findById(lender.getOwnerId());

        log.info("PaymentService initiate Cashfree NachSchedule request : {} ", request);

        PlanDetails planDetails = planDetailsService.createCashfreeNewPlan(request, Boolean.TRUE);

        SubscriptionDetails subscriptionDetails = subscriptionDetailsService.createCashfreeNewSubscription(request, lender, borrower, planDetails.getPlanId(), true);
        response.setAuthLink(subscriptionDetails.getAuthLink());

        LineOfCredit lineOfCredit = lineOfCreditService.createLineOfCredit(lender.getId(), borrower.getId(), request.getEmail());
        response.setLocId(lineOfCredit.getId());

        Loans loans = loanService.createLoanForReceive(request, lender.getId(), borrower.getId(), lineOfCredit.getId(), planDetails, subscriptionDetails, partnerEnum, lender, lenderOwner, borrower);
        response.setLoanId(loans.getId());
        response.setKey(loans.getKey());
        response.setPartner(loans.getPartner().name());

        List<InstallmentDiscount> installmentDiscounts = installmentDiscountRepository.findByLoanId(loans.getId());

        // default schedule creation will be 1 i.e. 1st schedule. in case there is discount applied then we create till last discount schedule
        // Ex: If in case of monthly discount, if last discount is applied on 8th installment, we create 8 schedules in total.
        int scheduleCreationCount = 1;

        Map<Integer, InstallmentDiscount> installmentDiscountMap = new HashMap<>();
        if(!CollectionUtils.isEmpty(installmentDiscounts)) {

            installmentDiscountMap = installmentDiscounts.stream()
                    .collect(Collectors.toMap(
                            InstallmentDiscount::getInstallmentNumber, // key: installmentNumber
                            installmentDiscount -> installmentDiscount // value: InstallmentDiscount object
                    ));

            for(InstallmentDiscount obj : installmentDiscounts) {
                if(obj.getInstallmentNumber() > scheduleCreationCount)
                    scheduleCreationCount = obj.getInstallmentNumber();
            }
        }

        Optional<SocietyDetails> societyDetailsOptional;
        SocietyDetails societyDetails = null;
        if(loans.getSocietyFlatId() != null) {
            societyDetailsOptional = societyDetailsRepository.findByAdminId(loans.getLenderId());
            if(societyDetailsOptional.isPresent())
                societyDetails = societyDetailsOptional.get();
        }

        List<SchedulePaymentDto> schedulePaymentDtos = new ArrayList<>();

        if(request.getIsPostPaid() == null || request.getIsPostPaid().equals(Boolean.TRUE) ) {
            Iterable<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.createRepaymentSchedule(loans.getId(), request, PartnerEnum.CASHFREE);
        }
        else if(request.getIsPostPaid().equals(Boolean.FALSE)) {
            SchedulePaymentDto schedulePaymentDto;
            LocalDate payDate = request.getStartDate();

            for(int i = 1 ; i <= scheduleCreationCount; i++) {

                Double authAmount = request.getAmount();
                Double discountAmount = 0D;
                LocalDate schedulePayDate = payDate;

                if(discountUtils.isMembershipDiscount(request.getDiscountCode()) || societyDetails != null ) {
                    if (installmentDiscountMap.get(i) != null) {
                        InstallmentDiscount obj = installmentDiscountMap.get(i);
                        discountAmount = obj.getDiscountAmount();
                        obj.setIsApplied(Boolean.TRUE);
                        installmentDiscountRepository.save(obj);
                    }
                } else if(discountUtils.isRecurringDiscount(request.getDiscountCode())) {
                    Double chargeAmount = request.getAmount().compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT : request.getAmount();
                    discountAmount = discountUtils.calculateDiscountedAmount(lender.getPhoneNumber(), request.getDiscountCode(), chargeAmount);
                }

                if(StringUtils.isNotEmpty(lender.getCategory()) && lender.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY) && loans.getSocietyFlatId() != null) {
                    LocalDate today = LocalDate.now();
                    if(!today.equals(schedulePayDate)) {
                        schedulePayDate = schedulePayDate.withDayOfMonth(1);
                    }
                }

                int currentHour = LocalDateTime.now().getHour();


                while (authAmount > 0) {
                    if (authAmount.compareTo(CHARGE_LIMIT) > 0) {
                        schedulePaymentDto = SchedulePaymentDto.builder()
                                .amount(CHARGE_LIMIT)
                                .paymentDate(schedulePayDate)
                                .updatedPaymentDate(schedulePayDate)
                                .discountAmount(discountAmount.compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT - 1 : discountAmount)
                                .build();
                    } else {
                        schedulePaymentDto = SchedulePaymentDto.builder()
                                .amount(authAmount)
                                .paymentDate(schedulePayDate)
                                .updatedPaymentDate(schedulePayDate)
                                .discountAmount(discountAmount)
                                .build();
                    }

                    authAmount = authAmount - CHARGE_LIMIT;

                    if(discountAmount.compareTo(CHARGE_LIMIT) > 0)
                        discountAmount = discountAmount - CHARGE_LIMIT;
                    else
                        discountAmount = 0D;

                    if(authAmount > 0) {
                        schedulePayDate = schedulePayDate.plusDays(1L);
                    }

                    schedulePaymentDtos.add(schedulePaymentDto);
                }

                payDate = schedulePayDate;
                payDate = dateUtils.nextScheduleDate(loans.getTenure(), payDate);
            }

            request.setSchedulePaymentDtos(schedulePaymentDtos);

            int i = 1;
            for (SchedulePaymentDto dto : request.getSchedulePaymentDtos()) {
                repaymentScheduleService.createReceiveRepaymentSchedule(loans.getId(), dto, i++, RepaymentStatus.INITIALIZED, PartnerEnum.CASHFREE, loans.getSocietyFlatId());
            }

    //            Integer installmentCount = loans.getInstallmentCount() != null ? loans.getInstallmentCount() : scheduleCreationCount;
    //            installmentCount++;
            loans.setInstallmentCount(scheduleCreationCount);
            loans = loanService.saveLoansObj(loans);

        }

        // Auth flow
        String merchantTrxId = UUID.randomUUID().toString();
        LocalDate today = LocalDate.now();

        if(request.getRequestType().equals("qrcode")) {

            CreateAuthNewRequest.PaymentMethod.Upi qrCodeupi = new CreateAuthNewRequest.PaymentMethod.Upi();
            qrCodeupi.setChannel("qrcode");

            CreateAuthNewRequest.PaymentMethod paymentMethod = new CreateAuthNewRequest.PaymentMethod();
            paymentMethod.setUpi(qrCodeupi);

            CreateAuthNewRequest qrAuthNewRequest = CreateAuthNewRequest.builder()
                    .paymentMethod(paymentMethod)
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .paymentId(merchantTrxId)
                    .paymentType("AUTH")
                    .paymentRemarks("Subscription auth request")
                    .subscriptionSessionId(subscriptionDetails.getSubscriptionSessionId())
                    .build();

            String url = cashFreeSubscriptionChargeNewUrl;

            Headers.Builder builder = new Headers.Builder();
            builder.add("x-api-version", "2023-08-01");
            builder.add("X-Client-Id", cashFreeClientId);
            builder.add("X-Client-Secret", cashFreeClientSecret);
            builder.add("content-type","application/json");
            builder.add("x-request-id",  UUID.randomUUID().toString());
            builder.add("x-idempotency-key",  UUID.randomUUID().toString());
            Headers headers = builder.build();

            NewQRAuthResponse qrAuthResponse =  httpService.executePost(url, headers,
                    qrAuthNewRequest, new TypeReference<>() {
                    });

            if(qrAuthResponse == null || StringUtils.isEmpty(qrAuthResponse.getPaymentStatus()) )
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);


            RepaymentAttempts attempts = RepaymentAttempts.builder()
                    .loanId(loans.getId())
                    .repaymentScheduleId(null)
                    .paymentId(merchantTrxId)
                    .repaymentDateAttempt(today)
                    .scheduledOn(today)
                    .status(RepaymentAttemptStatus.INITIATED.name())
                    .cfPaymentId(qrAuthResponse.getCfPaymentId())
                    .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
                    .paymentType("AUTH")
                    .amount(BigDecimal.ONE)
                    .discount(BigDecimal.ZERO)
                    .description(null)
                    .partner(PartnerEnum.CASHFREE.name())
                    .build();

            repaymentAttemptsRepository.save(attempts);

            response.setQrDetails(qrAuthResponse.getData());

            String data = objectMapper.writeValueAsString(qrAuthResponse.getData());
            loans.setQrAuthData(data);
            loanService.saveLoansObj(loans);

        }

        else if(request.getRequestType().equals("link")) {

            CreateAuthNewRequest.PaymentMethod.Upi upi = new CreateAuthNewRequest.PaymentMethod.Upi();
            upi.setChannel("link");

            CreateAuthNewRequest.PaymentMethod paymentMethod = new CreateAuthNewRequest.PaymentMethod();
            paymentMethod.setUpi(upi);

            CreateAuthNewRequest linkAuthRequest = CreateAuthNewRequest.builder()
                    .paymentMethod(paymentMethod)
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .paymentId(merchantTrxId)
                    .paymentType("AUTH")
                    .paymentRemarks("Subscription auth request")
                    .subscriptionSessionId(subscriptionDetails.getSubscriptionSessionId())
                    .build();

            // Log linkAuthRequest as JSON
            try {
                ObjectMapper mapper = new ObjectMapper();
                String linkAuthRequestJson = mapper.writeValueAsString(linkAuthRequest);
                log.info("CashFree Link Auth Request JSON: {}", linkAuthRequestJson);
            } catch (JsonProcessingException e) {
                log.info("CashFree Link Auth Request: {}", linkAuthRequest);
            }

            String url = cashFreeSubscriptionChargeNewUrl;

            Headers.Builder builder = new Headers.Builder();
            builder.add("x-api-version", "2023-08-01");
            builder.add("X-Client-Id", cashFreeClientId);
            builder.add("X-Client-Secret", cashFreeClientSecret);
            builder.add("content-type","application/json");
            builder.add("x-request-id",  UUID.randomUUID().toString());
            builder.add("x-idempotency-key",  UUID.randomUUID().toString());
            Headers headers = builder.build();


            NewLinkAuthResponse newLinkAuthResponse =  httpService.executePost(url, headers,
                    linkAuthRequest, new TypeReference<>() {
                    });

            if(newLinkAuthResponse == null || StringUtils.isEmpty(newLinkAuthResponse.getPaymentStatus()) )
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);

            // To add link data in auth payment

            RepaymentAttempts attempts = RepaymentAttempts.builder()
                    .loanId(loans.getId())
                    .repaymentScheduleId(null)
                    .paymentId(merchantTrxId)
                    .repaymentDateAttempt(today)
                    .scheduledOn(today)
                    .status(RepaymentAttemptStatus.INITIATED.name())
                    .cfPaymentId(newLinkAuthResponse.getCfPaymentId())
                    .cfSubscriptionId(subscriptionDetails.getCfSubscriptionId())
                    .paymentType("AUTH")
                    .amount(BigDecimal.ONE)
                    .discount(BigDecimal.ZERO)
                    .description(null)
                    .partner(PartnerEnum.CASHFREE.name())
                    .build();

            repaymentAttemptsRepository.save(attempts);
            response.setLinkDetails(newLinkAuthResponse.getData());

            String data = objectMapper.writeValueAsString(newLinkAuthResponse.getData());
            loans.setLinkAuthData(data);
            loanService.saveLoansObj(loans);
        }

        return response;
    }


    public ScheduleResponse initiateDecentroReceiveSchedule(ScheduleRequest request, Long loggedInUserId, String action, Long lenderInvoiceId) throws ApplicationException, ParseException, JsonProcessingException {
        ScheduleResponse response = new ScheduleResponse();
        ObjectMapper objectMapper = new ObjectMapper();

        // setting is postpaid to true for now.. Because of bug in app
        request.setIsPostPaid(Boolean.TRUE);
        //request.setTenure("OneTime");

        log.info("PaymentService Decentro initiateReceiveSchedule request : {} ", request);

        User lender = null;
        User borrower = null;

        if(action.equalsIgnoreCase("receive"))
            lender = userService.findById(loggedInUserId);
        else if(action.equalsIgnoreCase("pay")) {
            borrower = userService.findById(loggedInUserId);
        }

        Boolean onboardLender = false;
        Boolean onboardBorrower = false;

        if(action.equalsIgnoreCase("receive")) {
            if (request.getIsBbpsPayment() == null || request.getIsBbpsPayment().equals(Boolean.FALSE))
                borrower = userService.findByPhoneNumber(request.getPhoneNumber());
            else
                borrower = userService.findByPhoneNumber(BBPS_SYSTEM_PHONE);

            if (borrower == null) {
                borrower = userService.createUser(request.getPhoneNumber(), null, null);
                onboardBorrower = true;
                // Call partner program master service for onboarding program
                List<PartnerProgramMaster> onboardingPrograms = partnerProgramMasterService.findActiveProgramByType("ONBOARDING_PROGRAM");
                if (onboardingPrograms != null && !onboardingPrograms.isEmpty()) {
                    log.info("Found {} active onboarding programs for newly created borrower: {}", onboardingPrograms.size(), borrower.getId());
                } else {
                    log.info("No active onboarding programs found for newly created borrower: {}", borrower.getId());
                }
            }
        }

        else if(action.equalsIgnoreCase("pay")) {
            if (request.getIsBbpsPayment() == null || request.getIsBbpsPayment().equals(Boolean.FALSE))
                lender = userService.findByPhoneNumber(request.getPhoneNumber());
            else
                lender = userService.findByPhoneNumber(BBPS_SYSTEM_PHONE);

            if (lender == null) {
                lender = userService.createUser(request.getPhoneNumber(), null, null);
                
                // Call partner program master service for onboarding program
                List<PartnerProgramMaster> onboardingPrograms = partnerProgramMasterService.findActiveProgramByType("ONBOARDING_PROGRAM");
                if (onboardingPrograms != null && !onboardingPrograms.isEmpty()) {
                    log.info("Found {} active onboarding programs for newly created lender: {}", onboardingPrograms.size(), lender.getId());
                } else {
                    log.info("No active onboarding programs found for newly created lender: {}", lender.getId());
                }
            }
        }

        if(lender == null)
            throw new ApplicationException("Lender user not found", HttpStatus.BAD_REQUEST);

        if(borrower == null)
            throw new ApplicationException("Borrower user not found", HttpStatus.BAD_REQUEST);

        if(lender.getId().equals(borrower.getId()))
            throw new ApplicationException("Not allowed to transact with own.", HttpStatus.BAD_REQUEST);

        User lenderOwner = null;
        if(lender.getOwnerId() != null)
            lenderOwner = userService.findById(lender.getOwnerId());

        PlanDetails planDetails = PlanDetails.builder().planId(UUID.randomUUID().toString()).build();

        SubscriptionDetails subscriptionDetails = subscriptionDetailsService.createDecentroNewSubscription(request, lender, borrower, planDetails.getPlanId());

        LineOfCredit lineOfCredit = lineOfCreditService.createLineOfCredit(lender.getId(), borrower.getId(), request.getEmail());
        response.setLocId(lineOfCredit.getId());

        Loans loans = loanService.createLoanForReceive(request, lender.getId(), borrower.getId(), lineOfCredit.getId(), planDetails, subscriptionDetails, PartnerEnum.DECENTRO, lender, lenderOwner, borrower);
        response.setLoanId(loans.getId());
        response.setKey(loans.getKey());
        response.setPartner(loans.getPartner().name());
        response.setDecentroMandateLinks(subscriptionDetails.getDecentroMandateLinks());

        List<InstallmentDiscount> installmentDiscounts = installmentDiscountRepository.findByLoanId(loans.getId());

        // default schedule creation will be 1 i.e. 1st schedule. in case there is discount applied then we create till last discount schedule
        // Ex: If in case of monthly discount, if last discount is applied on 8th installment, we create 8 schedules in total.
        int scheduleCreationCount = 2;

        Map<Integer, InstallmentDiscount> installmentDiscountMap = new HashMap<>();
        if(!CollectionUtils.isEmpty(installmentDiscounts)) {

            installmentDiscountMap = installmentDiscounts.stream()
                    .collect(Collectors.toMap(
                            InstallmentDiscount::getInstallmentNumber, // key: installmentNumber
                            installmentDiscount -> installmentDiscount // value: InstallmentDiscount object
                    ));

            for(InstallmentDiscount obj : installmentDiscounts) {
                if(obj.getInstallmentNumber() > scheduleCreationCount)
                    scheduleCreationCount = obj.getInstallmentNumber();
            }
        }

        List<SchedulePaymentDto> schedulePaymentDtos = new ArrayList<>();

        Optional<SocietyDetails> societyDetailsOptional;
        Optional<SocietyFlats> societyFlatsOptional;
        SocietyDetails societyDetails = null;
        if(loans.getSocietyFlatId() != null) {
            societyDetailsOptional = societyDetailsRepository.findByAdminId(loans.getLenderId());
            if(societyDetailsOptional.isPresent())
                societyDetails = societyDetailsOptional.get();

            societyFlatsOptional = societyFlatsRepository.findById(loans.getSocietyFlatId());

            if(societyFlatsOptional.isPresent()) {
                SocietyFlats societyFlats = societyFlatsOptional.get();
                if(societyFlats.getMaintenanceFees() == null || societyFlats.getMaintenanceFees() == 0) {
                    societyFlats.setMaintenanceFees(loans.getLoanAmount().intValue());
                    societyFlats = societyFlatsRepository.save(societyFlats);
                }
            }
        }



         if(request.getIsPostPaid() == null || request.getIsPostPaid().equals(Boolean.TRUE) ) {
            Iterable<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.createRepaymentSchedule(loans.getId(), request, PartnerEnum.DECENTRO);
             loans.setLenderInvoiceId(lenderInvoiceId);
             loans = loanService.saveLoansObj(loans);
         } else if(request.getIsPostPaid().equals(Boolean.FALSE)) {
             SchedulePaymentDto schedulePaymentDto;
             LocalDate payDate = request.getStartDate();

             log.info("------------ scheduleCreationCount : {} ", scheduleCreationCount);

             for(int i = 1 ; i <= scheduleCreationCount; i++) {

                 Double authAmount = request.getAmount();
                 Double discountAmount = 0D;
                 LocalDate schedulePayDate = payDate;

                 if(StringUtils.isNotEmpty(lender.getCategory()) && lender.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY) && loans.getSocietyFlatId() != null) {
                     LocalDate today = LocalDate.now();
                     if(!today.equals(schedulePayDate)) {
                         schedulePayDate = schedulePayDate.withDayOfMonth(1);
                     }
                 }

                 if(discountUtils.isMembershipDiscount(request.getDiscountCode()) || societyDetails != null) {
                     if (installmentDiscountMap.get(i) != null) {
                         InstallmentDiscount obj = installmentDiscountMap.get(i);
                         discountAmount = obj.getDiscountAmount();
                         obj.setIsApplied(Boolean.TRUE);
                         installmentDiscountRepository.save(obj);
                     }
                 } else if(discountUtils.isRecurringDiscount(request.getDiscountCode())) {
                     Double chargeAmount = request.getAmount().compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT : request.getAmount();
                     discountAmount = discountUtils.calculateDiscountedAmount(lender.getPhoneNumber(), request.getDiscountCode(), chargeAmount);
                 }

                 log.info("------------ discountAmount : {} ", discountAmount);

                 LocalDate today = LocalDate.now();

                 int currentHour = LocalDateTime.now().getHour();


                 boolean updateDate = Boolean.TRUE;

                 while (authAmount > 0) {

                     if (authAmount.compareTo(CHARGE_LIMIT) > 0) {

                         schedulePaymentDto = SchedulePaymentDto.builder()
                                 .amount(CHARGE_LIMIT)
                                 .paymentDate(schedulePayDate)
                                 .updatedPaymentDate(schedulePayDate)
                                 .discountAmount(discountAmount.compareTo(CHARGE_LIMIT) > 0 ? CHARGE_LIMIT : discountAmount)
                                 .createNextPayment(i == 1 ? Boolean.FALSE : Boolean.TRUE)
                                 .build();

                     } else {
                         schedulePaymentDto = SchedulePaymentDto.builder()
                                 .amount(authAmount)
                                 .paymentDate(schedulePayDate)
                                 .updatedPaymentDate(schedulePayDate)
                                 .discountAmount(discountAmount)
                                 .createNextPayment(i == 1 ? Boolean.FALSE : Boolean.TRUE)
                                 .build();
                     }


                     authAmount = authAmount - CHARGE_LIMIT;

                     if(discountAmount.compareTo(CHARGE_LIMIT) > 0)
                         discountAmount = discountAmount - CHARGE_LIMIT;
                     else
                         discountAmount = 0D;

                     if(authAmount > 0) {
                         schedulePayDate = schedulePayDate.plusDays(1L);
                     }

                     schedulePaymentDtos.add(schedulePaymentDto);
                 }

                 //payDate = schedulePayDate;

                 payDate = dateUtils.nextScheduleDate(loans.getTenure(), payDate);

                 // No such condition in decentro, we can raise predebit and presentation request at any time
//                if (currentHour > 18 && payDate.equals(LocalDate.now().plusDays(1L))) {
//                    payDate = payDate.plusDays(1L);
//                }
             }

             request.setSchedulePaymentDtos(schedulePaymentDtos);

             int i = 1;
             for (SchedulePaymentDto dto : request.getSchedulePaymentDtos()) {
                 repaymentScheduleService.createReceiveRepaymentSchedule(loans.getId(), dto, i++, RepaymentStatus.INITIALIZED, PartnerEnum.DECENTRO, loans.getSocietyFlatId());
             }

             loans.setInstallmentCount(scheduleCreationCount);
             loans.setLenderInvoiceId(lenderInvoiceId);
             loans = loanService.saveLoansObj(loans);

             if(onboardBorrower == Boolean.TRUE) {
                 userBonusService.createUserBonus(lender.getId(), loans.getId(), ProgramType.ONBOARDING_PROGRAM.name(), borrower.getId());
             }
         }
        return response;
    }

    /**
     * Create loans by active Nach
     * @param nach the Nach object
     * @param lender the lender user
     * @param borrower the borrower user
     * @param request the schedule request
     * @return created Loans object
     */
    public Loans createLoansByActiveNach(Nach nach, User lender, User borrower, ScheduleRequest request) throws ApplicationException, ParseException, JsonProcessingException {
        log.info("Creating loan by active Nach ID: {} for lender: {} and borrower: {}", nach.getId(), lender.getId(), borrower.getId());

        User lenderOwner = null;
        if(lender.getOwnerId() != null)
            lenderOwner = userService.findById(lender.getOwnerId());

        // Create LineOfCredit using existing Nach details
        LineOfCredit lineOfCredit = lineOfCreditService.createLineOfCredit(lender.getId(), borrower.getId(), request.getEmail());

        PlanDetails planDetails = PlanDetails.builder()
                .planId(nach.getPlanId())
                .build();

        // Create SubscriptionDetails from Nach
        SubscriptionDetails subscriptionDetails = SubscriptionDetails.builder()
                .subscriptionId(nach.getSubscriptionId())
                .cfSubscriptionId(nach.getSubRefId() != null ? nach.getSubRefId().toString() : null)
                .build();

        // Create Loans using Nach details
        Loans loans = loanService.createLoanForReceive(
                request, 
                lender.getId(), 
                borrower.getId(), 
                lineOfCredit.getId(), 
                planDetails, 
                subscriptionDetails, 
                nach.getPartner(),
                lender,
                lenderOwner,
                borrower
        );

        // Copy additional details from Nach to Loans
        loans.setPlanId(nach.getPlanId());
        loans.setSubscriptionId(nach.getSubscriptionId());
        loans.setSubRefId(nach.getSubRefId());
        loans.setPartner(nach.getPartner());
        loans.setQrAuthData(nach.getQrAuthData());
        loans.setLinkAuthData(nach.getLinkAuthData());
        loans.setKey(nach.getKey());
        loans.setCirclePayNachId(nach.getId());

        // Save the updated loans
        loans = loanService.saveLoansObj(loans);

        // Create RepaymentSchedule using schedulePaymentDtos from request
        if (request.getSchedulePaymentDtos() != null && !request.getSchedulePaymentDtos().isEmpty()) {
            log.info("Creating repayment schedules for loan ID: {}", loans.getId());

            int scheduleIndex = 1;
            for (SchedulePaymentDto dto : request.getSchedulePaymentDtos()) {
                repaymentScheduleService.createReceiveRepaymentSchedule(
                        loans.getId(), 
                        dto, 
                        scheduleIndex++, 
                        RepaymentStatus.INITIALIZED,
                        nach.getPartner(), 
                        loans.getSocietyFlatId()
                );
            }

            // Update loan installment count
            loans.setInstallmentCount(request.getSchedulePaymentDtos().size());
            loans = loanService.saveLoansObj(loans);
        }

        log.info("Loan created successfully with ID: {} for Nach ID: {}", loans.getId(), nach.getId());
        return loans;
    }



    public ScheduleResponse initiateCashfreeNachSetup(NachConnectRequest request, User borrower, PartnerEnum partnerEnum ) throws ApplicationException, ParseException, JsonProcessingException {
        ScheduleResponse response = new ScheduleResponse();

        log.info("PaymentService initiateCashfreeNachSchedule request : {} ", request);

        PlanDetails planDetails = planDetailsService.createCashfreeNachPlan(request);

        SubscriptionDetails subscriptionDetails = subscriptionDetailsService.createCashfreeNachConnect(request, borrower, planDetails.getPlanId(), true);
        response.setAuthLink(subscriptionDetails.getAuthLink());

        // Auth flow
        String merchantTrxId = UUID.randomUUID().toString();

        if(request.getRequestType().equals("qrcode")) {

            CreateAuthNachRequest.PaymentMethod.Enach enach = CreateAuthNachRequest.PaymentMethod.Enach.builder()
                    .authMode("aadhaar")
                    .channel("qrcode")
                    .accountBankCode("ICIC")
                    .accountHolderName("Manish Kumar")
                    .accountIfsc("ICIC0000399")
                    .accountNumber("039901578014")
                    .accountType("SAVINGS")
                    .build();

            CreateAuthNachRequest.PaymentMethod paymentMethod = CreateAuthNachRequest.PaymentMethod.builder()
                    .enach(enach)
                    .build();

            CreateAuthNachRequest qrAuthNewRequest = CreateAuthNachRequest.builder()
                    .paymentMethod(paymentMethod)
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .paymentId(merchantTrxId)
                    .paymentType("AUTH")
                    .paymentRemarks("Subscription auth request")
                    .subscriptionSessionId(subscriptionDetails.getSubscriptionSessionId())
                    .build();

            String url = cashFreeSubscriptionChargeNewUrl;

            Headers.Builder builder = new Headers.Builder();
            builder.add("x-api-version", "2023-08-01");
            builder.add("X-Client-Id", cashFreeClientId);
            builder.add("X-Client-Secret", cashFreeClientSecret);
            builder.add("content-type","application/json");
            builder.add("x-request-id",  UUID.randomUUID().toString());
            builder.add("x-idempotency-key",  UUID.randomUUID().toString());
            Headers headers = builder.build();

            NewQRAuthResponse qrAuthResponse =  httpService.executePost(url, headers,
                    qrAuthNewRequest, new TypeReference<>() {
                    });

            if(qrAuthResponse == null || StringUtils.isEmpty(qrAuthResponse.getPaymentStatus()) )
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        else if(request.getRequestType().equals("link")) {

            CreateAuthNachRequest.PaymentMethod.Enach enach = CreateAuthNachRequest.PaymentMethod.Enach.builder()
                    .authMode("aadhaar")
                    .channel("link")
                    .accountBankCode("ICIC")
                    .accountHolderName("Manish Kumar")
                    .accountIfsc("ICIC0000399")
                    .accountNumber("039901578014")
                    .accountType("SAVINGS")
                    .build();

            CreateAuthNachRequest.PaymentMethod paymentMethod = CreateAuthNachRequest.PaymentMethod.builder()
                    .enach(enach)
                    .build();

            CreateAuthNachRequest linkAuthRequest = CreateAuthNachRequest.builder()
                    .paymentMethod(paymentMethod)
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .paymentId(merchantTrxId)
                    .paymentType("AUTH")
                    .paymentRemarks("Subscription auth request")
                    .subscriptionSessionId(subscriptionDetails.getSubscriptionSessionId())
                    .build();

            // Log linkAuthRequest as JSON
            try {
                ObjectMapper mapper = new ObjectMapper();
                String linkAuthRequestJson = mapper.writeValueAsString(linkAuthRequest);
                log.info("CashFree Link Auth Request JSON: {}", linkAuthRequestJson);
            } catch (JsonProcessingException e) {
                log.info("CashFree Link Auth Request: {}", linkAuthRequest);
            }

            String url = cashFreeSubscriptionChargeNewUrl;

            // Convert request to JSON
            ObjectMapper objectMapper = new ObjectMapper();
            String jsonRequest;
            try {
                jsonRequest = objectMapper.writeValueAsString(linkAuthRequest);
            } catch (Exception e) {
                throw new RuntimeException("Error converting request to JSON", e);
            }

            // Set headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
            headers.set("x-api-version", "2025-01-01");
            headers.set("X-Client-Id", cashFreeClientId);
            headers.set("X-Client-Secret", cashFreeClientSecret);
            headers.set("x-request-id", UUID.randomUUID().toString());
            headers.set("x-idempotency-key", UUID.randomUUID().toString());

            // Create HTTP entity
            HttpEntity<String> requestEntity = new HttpEntity<>(jsonRequest, headers);

            // Make the request
            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<NachAuthResponse> httpResponse = null;

            try {
                httpResponse = restTemplate.exchange(url, HttpMethod.POST, requestEntity, NachAuthResponse.class);
            } catch (RestClientException ex) {
                log.error("Failed to initiate CashFree Nach Link Auth Request: {}", ex.getMessage());
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);
            }

            // Print response
            log.info("CashFree Nach Link Auth Response Code: {}", httpResponse.getStatusCode().value());
            log.info("CashFree Nach Link Auth Response Body: {}", httpResponse.getBody());

            if (httpResponse.getStatusCode().value() != 200) {
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);
            }

            NachAuthResponse nachAuthResponse = httpResponse.getBody();
            if(nachAuthResponse == null || StringUtils.isEmpty(nachAuthResponse.getPaymentStatus()) )
                throw new ApplicationException("Subscription Not created", HttpStatus.INTERNAL_SERVER_ERROR);

            // For eNACH, we need to redirect user to NPCI for mandate authorization
            if("custom".equals(nachAuthResponse.getAction()) && nachAuthResponse.getData() != null) {
                log.info("eNACH redirect required to URL: {}", nachAuthResponse.getData().getUrl());
                log.info("Payment Status: {}, CF Payment ID: {}", nachAuthResponse.getPaymentStatus(), nachAuthResponse.getCfPaymentId());
                
                // Set the NPCI redirect URL in the response for frontend to handle
                response.setAuthLink(nachAuthResponse.getData().getUrl());
                response.setNpciPayload(nachAuthResponse.getData().getPayload());
                response.setCfPaymentId(nachAuthResponse.getCfPaymentId());
                response.setPaymentStatus(nachAuthResponse.getPaymentStatus());
            }

        }
        return response;
    }

//    public Map<String, Object> uploadInvoice(MultipartFile image, Long userId) throws Exception {
//        log.info("PaymentService uploadInvoice - filename: {}, userId: {}", image.getOriginalFilename(), userId);
//
//        // Upload to S3
//        String s3Path = s3Service.uploadImage(
//                image.getOriginalFilename(),
//                image.getBytes(),
//                image.getContentType()
//        );
//
//        // Create LenderInvoice entry
//        LenderInvoice lenderInvoice = LenderInvoice.builder()
//                .lenderId(userId)
//                .invoiceUrl(s3Path)
//                .status("UPLOADED")
//                .build();
//        lenderInvoice = lenderInvoiceRepository.save(lenderInvoice);
//        log.info("Created LenderInvoice entry with ID: {} for user: {}", lenderInvoice.getId(), userId);
//
//        // Start async processing of invoice data extraction and schedule creation
//        invoiceProcessingService.processInvoiceAsync(lenderInvoice.getId(), userId);
//
//        Map<String, Object> response = new HashMap<>();
//        response.put("originalFilename", image.getOriginalFilename());
//        response.put("size", image.getSize());
//        response.put("contentType", image.getContentType());
//        response.put("s3Path", s3Path);
//        response.put("bucketName", "your-invoice-bucket");
//        response.put("message", "Invoice uploaded successfully. Processing will continue asynchronously.");
//        response.put("lenderInvoiceId", lenderInvoice.getId());
//
//        return response;
//    }


    public Map<String, Object> uploadInvoiceOcr(MultipartFile image, Long userId) throws Exception {
        log.info("PaymentService uploadInvoiceOcr - filename: {}, userId: {}", image.getOriginalFilename(), userId);
        
        // Upload to S3
        String s3Path = s3Service.uploadImage(
                image.getOriginalFilename(), 
                image.getBytes(), 
                image.getContentType()
        );
        
        String presignedUrl = s3Service.getImageUrl(s3Path);
        
        // Extract text using Tesseract OCR
        String extractedText = extractTextFromImage(image.getBytes());
        log.info("OCR Extracted Text: {}", extractedText);
        
        // Process the OCR text with GPT-4o-mini
        String gptResponse = billParserService.parseInvoiceWithOpenAI(extractedText);
        log.info("GPT-4o-mini Response: {}", gptResponse);
        
        // Parse the GPT response into structured data
        Map<String, String> extractedData = parseGptResponse(gptResponse);
        
        Map<String, Object> response = new HashMap<>();
        response.put("originalFilename", image.getOriginalFilename());
        response.put("size", image.getSize());
        response.put("contentType", image.getContentType());
        response.put("s3Path", s3Path);
        response.put("presignedUrl", presignedUrl);
        response.put("bucketName", "your-invoice-bucket");
        response.put("ocrExtractedText", extractedText);
        response.put("gptResponse", gptResponse);
        response.put("extractedInvoiceData", extractedData);
        response.put("message", "Invoice uploaded and processed successfully using Tesseract OCR + GPT-4o-mini");
        
        return response;
    }

    private Map<String, String> parseGptResponse(String gptResponse) {
        Map<String, String> result = new HashMap<>();
        try {
            // Clean up the response
            String cleanResponse = gptResponse.trim();
            if (cleanResponse.startsWith("{")) {
                cleanResponse = cleanResponse.substring(1);
            }
            if (cleanResponse.endsWith("}")) {
                cleanResponse = cleanResponse.substring(0, cleanResponse.length() - 1);
            }

            String[] pairs = cleanResponse.split(",");
            for (String pair : pairs) {
                String[] keyValue = pair.split(":");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim().replace("\"", "");
                    String value = keyValue[1].trim().replace("\"", "");
                    result.put(key, value.equals("null") ? null : value);
                }
            }
        } catch (Exception e) {
            log.error("Error parsing GPT response: {}", gptResponse, e);
            result.put("error", "Failed to parse GPT response");
        }
        return result;
    }

    private String extractTextFromImage(byte[] imageBytes) {
        try {
            // Convert byte array to BufferedImage
            BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(imageBytes));
            
            if (bufferedImage == null) {
                log.error("Failed to convert byte array to BufferedImage");
                return "Error: Could not process image";
            }
            
            // Try to use Tesseract OCR
            return performTesseractOCR(bufferedImage);
            
        } catch (IOException e) {
            log.error("Error processing image for OCR", e);
            return "Image processing error: " + e.getMessage();
        } catch (Exception e) {
            log.error("Unexpected error during OCR extraction", e);
            return "OCR extraction failed due to unexpected error";
        }
    }

    private String performTesseractOCR(BufferedImage bufferedImage) {
        try {
            // --- Preprocess Image ---
            // Convert to grayscale
            BufferedImage grayImage = new BufferedImage(
                    bufferedImage.getWidth(),
                    bufferedImage.getHeight(),
                    BufferedImage.TYPE_BYTE_GRAY
            );
            Graphics2D g = grayImage.createGraphics();
            g.drawImage(bufferedImage, 0, 0, null);
            g.dispose();

            // Apply simple threshold (binarization)
            for (int y = 0; y < grayImage.getHeight(); y++) {
                for (int x = 0; x < grayImage.getWidth(); x++) {
                    int rgb = grayImage.getRGB(x, y) & 0xFF;
                    int newVal = (rgb < 128) ? 0x00 : 0xFF;
                    int newPixel = (newVal << 16) | (newVal << 8) | newVal;
                    grayImage.setRGB(x, y, (0xFF << 24) | newPixel);
                }
            }

            // --- Configure Tesseract ---
            Tesseract tesseract = new Tesseract();

            // IMPORTANT: set tessdata path
            tesseract.setDatapath("/opt/homebrew/Cellar/tesseract/5.5.1/share/tessdata");

            // Language
            tesseract.setLanguage("eng");

            // Use best engine (default: LSTM + Legacy)
            tesseract.setOcrEngineMode(3);

            // Page segmentation (invoices are blocky, so column or sparse text works better)
            tesseract.setPageSegMode(4); // try 11 if results still poor

            // Whitelist common invoice chars
            tesseract.setVariable("tessedit_char_whitelist",
                    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789.,:;₹$€£¥-+()/% ");

            // --- Run OCR ---
            String extractedText = tesseract.doOCR(grayImage);

            // --- Post Process ---
            if (extractedText != null) {
                extractedText = extractedText.trim()
                        .replaceAll("[|]", "1")  // fix common OCR confusion
                        .replaceAll("O0", "0")   // fix O vs 0
                        .replaceAll("S", "5");   // fix S vs 5
            }

            if (extractedText != null && !extractedText.isEmpty()) {
                log.info("OCR extraction successful. Text length: {} characters", extractedText.length());
                return extractedText;
            } else {
                log.warn("OCR extraction returned empty or null text");
                return "No text could be extracted from the image";
            }

        } catch (TesseractException e) {
            log.error("Tesseract OCR failed", e);
            return "OCR Error: " + e.getMessage();
        } catch (UnsatisfiedLinkError e) {
            log.error("Tesseract native library not found. Please install Tesseract on your system.", e);
            return "OCR service unavailable. Tesseract not installed on system. Please install using: brew install tesseract";
        } catch (Exception e) {
            log.error("Unexpected error during Tesseract OCR", e);
            return "OCR extraction failed: " + e.getMessage();
        }
    }



}
