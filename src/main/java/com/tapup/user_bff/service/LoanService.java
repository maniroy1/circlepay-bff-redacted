package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.app_enum.LoanStatus;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.loan.LoanApprovalDto;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.dto.request.ScheduleRequest;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.model.dto.DiscountDescription;
import com.tapup.user_bff.model.dto.MembershipConfig;
import com.tapup.user_bff.model.dto.UserData;
import com.tapup.user_bff.model.mongo.PlanDetails;
import com.tapup.user_bff.model.mongo.SubscriptionDetails;
import com.tapup.user_bff.repository.*;
import com.tapup.user_bff.utils.DiscountUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static com.tapup.user_bff.constants.ApplicationConstant.CHARGE_LIMIT;

@Slf4j
@Service
public class LoanService {

    private final LoansRepository loansRepository;
    private final UserRepository userRepository;
    private final LoansStagesService loansStagesService;
    private final InstallmentDiscountRepository installmentDiscountRepository;
    private final DiscountUtils discountUtils;
    private SocietyDetailsRepository societyDetailsRepository;
    private BillCategoryRepository billCategoryRepository;
    private UtilityBillAttributeRepository utilityBillAttributeRepository;
    private final UtilityBillService utilityBillService;
    private final SmsService smsService;
    private final LenderUserMappingRepository lenderUserMappingRepository;
    private final FirebaseNotificationService firebaseNotificationService;

    @Autowired
    public LoanService(LoansRepository loansRepository, UserRepository userRepository,
                       LoansStagesService loansStagesService, InstallmentDiscountRepository installmentDiscountRepository,
                       DiscountUtils discountUtils, SocietyDetailsRepository societyDetailsRepository,
                       BillCategoryRepository billCategoryRepository, UtilityBillAttributeRepository utilityBillAttributeRepository,
                       UtilityBillService utilityBillService, SmsService smsService,
                       LenderUserMappingRepository lenderUserMappingRepository, FirebaseNotificationService firebaseNotificationService) {
        this.loansRepository = loansRepository;
        this.userRepository = userRepository;
        this.loansStagesService = loansStagesService;
        this.installmentDiscountRepository = installmentDiscountRepository;
        this.discountUtils = discountUtils;
        this.societyDetailsRepository = societyDetailsRepository;
        this.billCategoryRepository = billCategoryRepository;
        this.utilityBillAttributeRepository = utilityBillAttributeRepository;
        this.utilityBillService = utilityBillService;
        this.smsService = smsService;
        this.lenderUserMappingRepository = lenderUserMappingRepository;
        this.firebaseNotificationService = firebaseNotificationService;
    }

    public Loans saveLoansObj(Loans loans) {
        return loansRepository.save(loans);
    }

    public Loans createLoan(ScheduleRequest request, Long lenderId, Long borrowerId, Long locId,
                            PlanDetails planDetails, SubscriptionDetails subscriptionDetails, PartnerEnum partnerEnum,
                            User lender, User lenderOwner, User borrower) {
        try {
            log.info("createLoan started with request : {}", request);
            Loans loans = Loans.builder()
                    .lenderId(lenderId)
                    .borrowerId(borrowerId)
                    .status(LoanStatus.INITIALIZED.name())
                    .tenureInDays(request.getTenorDays())
                    .tenure(request.getTenure())
                    .deliveryDate(request.getFinalPaymentDate())
                    .dailyPayAmount(BigDecimal.valueOf(request.getSchedulePaymentDtos().get(0).getAmount()))
                    .loanAmount(BigDecimal.valueOf(request.getAmount()))
                    .adminFee(BigDecimal.ZERO)
                    .borrowerFee(BigDecimal.ZERO)
                    .lenderFee(BigDecimal.ZERO)
                    .locId(locId)
                    .planId(planDetails.getPlanId())
                    .subscriptionId(subscriptionDetails.getSubscriptionId())
                    .subRefId(Integer.valueOf(subscriptionDetails.getCfSubscriptionId()))
                    .partner(partnerEnum)
                    .isPostPaid(request.getIsPostPaid() != null ? request.getIsPostPaid() : Boolean.TRUE)
                    .startDate(LocalDate.now())
                    .key(RandomStringUtils.randomAlphanumeric(10).toUpperCase())
                    .installmentCount(1)
                    .isBbpsPayment(request.getIsBbpsPayment())
                    .borrowerBusinessName(StringUtils.isNotEmpty(request.getBorrowerBusinessName()) ? request.getBorrowerBusinessName() : borrower.getBusinessName())
                    .borrowerName((StringUtils.isNotEmpty(borrower.getFirstName()) ? borrower.getFirstName() : "") +
                            (StringUtils.isNotEmpty(borrower.getLastName()) ? " " + borrower.getLastName() : "").trim())
                    .borrowerPhoneNumber(borrower.getPhoneNumber())
                    .lenderName((StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "") +
                            (StringUtils.isNotEmpty(lender.getLastName()) ? " " + lender.getLastName() : "").trim())
                    .lenderPhoneNumber(lender.getPhoneNumber())
                    .lenderOwnerName((lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "") +
                    (lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getLastName()) ? " " + lenderOwner.getLastName() : "").trim())
                    .lenderOwnerBusinessName(lenderOwner != null ? lenderOwner.getBusinessName() : null)
                    .lenderOwnerPhoneNumber(lenderOwner != null ? lenderOwner.getPhoneNumber() : null)
                    .build();

            // If it's a BBPS payment, set the bill category and utility bill attribute
            if (Boolean.TRUE.equals(request.getIsBbpsPayment())) {
                log.info("Setting up BBPS payment details for loan");
                
                // Set bill category if provided
                if (request.getBillCategoryId() != null) {
                    BillCategory billCategory = billCategoryRepository.findById(request.getBillCategoryId())
                            .orElseThrow(() -> new RuntimeException("Bill category not found with id: " + request.getBillCategoryId()));
                    loans.setBillCategory(billCategory);
                    log.info("Set bill category: {}", billCategory.getName());
                }
                
                // Set utility bill attribute if provided
                if (request.getUtilityBillAttributeId() != null) {
                    UtilityBillAttribute utilityBillAttribute = utilityBillAttributeRepository.findById(request.getUtilityBillAttributeId())
                            .orElseThrow(() -> new RuntimeException("Utility bill attribute not found with id: " + request.getUtilityBillAttributeId()));
                    loans.setUtilityBillAttribute(utilityBillAttribute);
                    log.info("Set utility bill attribute: {}", utilityBillAttribute.getBillerName());
                }
            }

            loans = loansRepository.save(loans);
            loansStagesService.createLoanStage(loans.getId(), loans.getStatus());
            
            // Check and create LenderUserMapping if it doesn't exist
            try {
                Optional<LenderUserMapping> optionalLenderUserMapping = lenderUserMappingRepository.findByLenderIdAndBorrowerId(lenderId, borrowerId);

                // Determine lender attributes - use lenderOwner if exists, otherwise use lender
                String mappingLenderName;
                String mappingLenderPhoneNumber;
                LenderUserMapping mapping;

                // Calculate date difference between today and first payment date
                LocalDate today = LocalDate.now();
                LocalDate firstPaymentDate = request.getSchedulePaymentDtos().get(0).getPaymentDate();
                long daysDifference = ChronoUnit.DAYS.between(today, firstPaymentDate);

                if (lenderOwner != null) {
                    mappingLenderName = (StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "") +
                            (StringUtils.isNotEmpty(lenderOwner.getLastName()) ? " " + lenderOwner.getLastName() : "");
                    mappingLenderName = mappingLenderName.trim();
                    mappingLenderPhoneNumber = lenderOwner.getPhoneNumber();
                } else {
                    mappingLenderName = (StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "") +
                            (StringUtils.isNotEmpty(lender.getLastName()) ? " " + lender.getLastName() : "");
                    mappingLenderName = mappingLenderName.trim();
                    mappingLenderPhoneNumber = lender.getPhoneNumber();
                }

                if (optionalLenderUserMapping.isEmpty()) {
                    // Create LenderUserMapping with loan values
                    mapping = LenderUserMapping.builder()
                            .lenderId(lenderOwner != null ? lenderOwner.getId() : lenderId)
                            .borrowerId(borrowerId)
                            .borrowerName(loans.getBorrowerName())
                            .borrowerPhoneNumber(loans.getBorrowerPhoneNumber())
                            .borrowerBusinessName(loans.getBorrowerBusinessName())
                            .borrowerOwnBusinessName(borrower.getBusinessName()) // Use borrower's direct business name
                            .lenderName(mappingLenderName)
                            .lenderPhoneNumber(mappingLenderPhoneNumber)
                            .tenor(loans.getTenure())
                            .installments(request.getSchedulePaymentDtos().size() - 1)
                            .payAfter((int) daysDifference)
                            .build();
                    
                    lenderUserMappingRepository.save(mapping);
                    log.info("Created new LenderUserMapping for lenderId: {}, borrowerId: {}", lenderId, borrowerId);
                } else {
                    log.debug("LenderUserMapping already exists for lenderId: {}, borrowerId: {}", lenderId, borrowerId);
                    mapping = optionalLenderUserMapping.get();

                    mapping.setBorrowerName(loans.getBorrowerName());
                    mapping.setBorrowerBusinessName(loans.getBorrowerBusinessName());
                    mapping.setBorrowerOwnBusinessName(borrower.getBusinessName());
                    mapping.setLenderName(mappingLenderName);
                    mapping.setLenderPhoneNumber(mappingLenderPhoneNumber);
                    mapping.setTenor(loans.getTenure());
                    mapping.setInstallments(request.getSchedulePaymentDtos().size() - 1);
                    mapping.setPayAfter((int) daysDifference);
                    mapping = lenderUserMappingRepository.save(mapping);
                }
            } catch (Exception e) {
                log.error("Error handling LenderUserMapping for lenderId: {}, borrowerId: {}", lenderId, borrowerId, e);
            }
            

            // Send mandate creation SMS to buyer (borrower)
            try {
                if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                    String ownerBusinessName = lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getBusinessName())
                        ? lenderOwner.getBusinessName()
                        : (StringUtils.isNotEmpty(lender.getBusinessName()) ? lender.getBusinessName() : lender.getFirstName());

                    // Find the latest payment date from schedulePaymentDtos
                    LocalDate paymentDate = request.getSchedulePaymentDtos().stream()
                        .map(SchedulePaymentDto::getPaymentDate)
                        .max(LocalDate::compareTo)
                        .orElse(loans.getDeliveryDate()); // Fallback to delivery date if no schedule dates

                    boolean smsResult = smsService.mandateCreationBuyerSms(
                        borrower.getPhoneNumber(),
                        loans.getLoanAmount(),
                        ownerBusinessName,
                        paymentDate,
                        null
                    );

                    log.info("Mandate creation buyer SMS sent to borrower {}: {}",
                        borrower.getPhoneNumber(), smsResult ? "SUCCESS" : "FAILED");
                    
                    // Send Firebase notification to borrower
                    try {
                        Map<String, String> params = new HashMap<>();
                        params.put("transactionId", loans.getId().toString());
                        
                        firebaseNotificationService.sendFcm(
                            borrower.getId(),
                            "Approve payment setup",
                            "Please approve ₹" + loans.getLoanAmount() + " to " + ownerBusinessName + ". No deduction now (₹1 verification only). Payment on " + paymentDate + ".",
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
                log.error("Error sending mandate creation SMS for loan: {}", loans.getId(), smsEx);
            }

            log.info("createLoan completed with loans : {}", loans);
            return loans;
        } catch (Exception e) {
            log.error("Error in createLoan", e);
            throw new RuntimeException("Error in createLoan", e);
        }
    }

    public Loans createLoanForReceive(ScheduleRequest request, Long lenderId, Long borrowerId, Long locId,
                            PlanDetails planDetails, SubscriptionDetails subscriptionDetails, PartnerEnum partnerEnum,
                                      User lender, User lenderOwner, User borrower) throws JsonProcessingException, ApplicationException {

        String mandateUri = "";

        Map<String, String> decentroMandateLinks = subscriptionDetails.getDecentroMandateLinks();
        if(!CollectionUtils.isEmpty(decentroMandateLinks) && decentroMandateLinks.get("common_uri") != null)
            mandateUri = decentroMandateLinks.get("common_uri");

        Loans loans = Loans.builder()
                .lenderId(lenderId)
                .borrowerId(borrowerId)
                .status(LoanStatus.INITIALIZED.name())
                .tenureInDays(request.getTenorDays())
                .tenure(request.getTenure())
                .deliveryDate(request.getFinalPaymentDate())
                .dailyPayAmount(BigDecimal.valueOf(request.getAmount()))
                .loanAmount(BigDecimal.valueOf(request.getAmount()))
                .adminFee(BigDecimal.ZERO)
                .borrowerFee(BigDecimal.ZERO)
                .lenderFee(BigDecimal.ZERO)
                .locId(locId)
                .planId(planDetails.getPlanId())
                .subscriptionId(subscriptionDetails.getSubscriptionId())
                .subRefId(StringUtils.isNotEmpty(subscriptionDetails.getCfSubscriptionId()) ? Integer.valueOf(subscriptionDetails.getCfSubscriptionId()) : null)
                .partner(partnerEnum)
                .isPostPaid(request.getIsPostPaid() != null ? request.getIsPostPaid() : Boolean.TRUE)
                .startDate(LocalDate.now())
                .key(RandomStringUtils.randomAlphanumeric(10).toUpperCase())
                .installmentCount(1)
                .discountCode(request.getDiscountCode())
                .decentroMandateId(subscriptionDetails.getDecentroMandateId())
                .decentroReferenceId(subscriptionDetails.getDecentroReferenceId())
                .societyFlatId(request.getSocietyFlatId())
                .isBbpsPayment(request.getIsBbpsPayment())
                .lenderRemarks(request.getLenderRemarks())
                .borrowerBusinessName(StringUtils.isNotEmpty(request.getBorrowerBusinessName()) ? request.getBorrowerBusinessName() : borrower.getBusinessName())
                .borrowerName((StringUtils.isNotEmpty(borrower.getFirstName()) ? borrower.getFirstName() : "").trim() +
                        (StringUtils.isNotEmpty(borrower.getLastName()) ? " " + borrower.getLastName() : ""))
                .borrowerPhoneNumber(borrower.getPhoneNumber())
                .lenderName((StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "").trim() +
                        (StringUtils.isNotEmpty(lender.getLastName()) ? " " + lender.getLastName() : ""))
                .lenderPhoneNumber(lender.getPhoneNumber())
                .lenderOwnerName((lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "").trim() +
                        (lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getLastName()) ? " " + lenderOwner.getLastName() : ""))
                .lenderOwnerBusinessName(lenderOwner != null ? lenderOwner.getBusinessName() : null)
                .lenderOwnerPhoneNumber(lenderOwner != null ? lenderOwner.getPhoneNumber() : null)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .build();

        loans = loansRepository.save(loans);
        loansStagesService.createLoanStage(loans.getId(), loans.getStatus());

        LenderUserMapping tempMapping = null;
        if(request.getLenderUserMappingId() != null) {
            tempMapping = lenderUserMappingRepository.findById(request.getLenderUserMappingId()).get();
            if(tempMapping != null) {
                loans.setPartyCode(tempMapping.getPartyCode());
                loans = loansRepository.save(loans);
            }
        }

        // Check and create LenderUserMapping if it doesn't exist
        try {
            Optional<LenderUserMapping> optionalLenderUserMapping = lenderUserMappingRepository.findByLenderIdAndBorrowerId(lenderOwner != null ? lenderOwner.getId() : lenderId, borrowerId);

            // Determine lender attributes - use lenderOwner if exists, otherwise use lender
            String mappingLenderName;
            String mappingLenderPhoneNumber;
            LenderUserMapping mapping;

            // Calculate date difference between today and first payment date
            LocalDate today = LocalDate.now();
            LocalDate firstPaymentDate = request.getSchedulePaymentDtos().get(0).getPaymentDate();
            long daysDifference = ChronoUnit.DAYS.between(today, firstPaymentDate);

            if (lenderOwner != null) {
                mappingLenderName = (StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "") +
                        (StringUtils.isNotEmpty(lenderOwner.getLastName()) ? " " + lenderOwner.getLastName() : "");
                mappingLenderName = mappingLenderName.trim();
                mappingLenderPhoneNumber = lenderOwner.getPhoneNumber();
            } else {
                mappingLenderName = (StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "") +
                        (StringUtils.isNotEmpty(lender.getLastName()) ? " " + lender.getLastName() : "");
                mappingLenderName = mappingLenderName.trim();
                mappingLenderPhoneNumber = lender.getPhoneNumber();
            }

            if (optionalLenderUserMapping.isEmpty()) {
                // Create LenderUserMapping with loan values
                mapping = LenderUserMapping.builder()
                        .lenderId(lenderOwner != null ? lenderOwner.getId() : lenderId)
                        .borrowerId(borrowerId)
                        .borrowerName(loans.getBorrowerName())
                        .borrowerPhoneNumber(loans.getBorrowerPhoneNumber())
                        .borrowerBusinessName(loans.getBorrowerBusinessName())
                        .borrowerOwnBusinessName(borrower.getBusinessName()) // Use borrower's direct business name
                        .lenderName(mappingLenderName)
                        .lenderPhoneNumber(mappingLenderPhoneNumber)
                        .tenor(loans.getTenure())
                        .installments(request.getSchedulePaymentDtos().size() - 1)
                        .payAfter((int) daysDifference)
                        .build();

                mapping = lenderUserMappingRepository.save(mapping);
                log.info("Created new LenderUserMapping for lenderId: {}, borrowerId: {}", lenderId, borrowerId);

                if(request.getLenderUserMappingId() != null) {
                    try {
                        log.info("Deleting lenderusermapping without phonenumber with id : {}", request.getLenderUserMappingId());
                        if(tempMapping != null) {
                            mapping.setPartyCode(tempMapping.getPartyCode());
                            mapping.setAddress(tempMapping.getAddress());
                            mapping = lenderUserMappingRepository.save(mapping);
                        }
                        lenderUserMappingRepository.deleteById(request.getLenderUserMappingId());
                    } catch (Exception exception) {
                        log.error("Error in removing lender user mapping with id : {} ", request.getLenderUserMappingId());
                    }

                }

            } else {
                log.debug("LenderUserMapping already exists for lenderId: {}, borrowerId: {}", lenderId, borrowerId);
                mapping = optionalLenderUserMapping.get();

                mapping.setBorrowerName(loans.getBorrowerName());
                mapping.setBorrowerBusinessName(loans.getBorrowerBusinessName());
                mapping.setBorrowerOwnBusinessName(borrower.getBusinessName());
                mapping.setLenderName(mappingLenderName);
                mapping.setLenderPhoneNumber(mappingLenderPhoneNumber);
                mapping.setTenor(loans.getTenure());
                mapping.setInstallments(request.getSchedulePaymentDtos().size() - 1);
                mapping.setPayAfter((int) daysDifference);
                mapping = lenderUserMappingRepository.save(mapping);
            }
        } catch (Exception e) {
            log.error("Error handling LenderUserMapping for lenderId: {}, borrowerId: {}", lenderId, borrowerId, e);
        }

//         Send mandate creation SMS to buyer (borrower)
        try {
            if (StringUtils.isNotEmpty(borrower.getPhoneNumber())
                    && (StringUtils.isNotEmpty(request.getRequestType()) && request.getRequestType().equalsIgnoreCase("link"))
                    && StringUtils.isNotEmpty(mandateUri)) {
                String ownerBusinessName = lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getBusinessName())
                    ? lenderOwner.getBusinessName()
                    : (StringUtils.isNotEmpty(lender.getBusinessName()) ? lender.getBusinessName() : lender.getFirstName());

                String appUrl = "https://circlepay.in/";
                // Find the latest payment date from schedulePaymentDtos
                LocalDate paymentDate = request.getSchedulePaymentDtos().stream()
                    .map(SchedulePaymentDto::getPaymentDate)
                    .max(LocalDate::compareTo)
                    .orElse(loans.getDeliveryDate()); // Fallback to delivery date if no schedule dates

                boolean smsResult = smsService.mandateCreationBuyerSms(
                        borrower.getPhoneNumber(),
                        loans.getLoanAmount(),
                        ownerBusinessName,
                        paymentDate,
                        mandateUri
                );

                log.info("Mandate creation buyer SMS sent to borrower {}: {}",
                    borrower.getPhoneNumber(), smsResult ? "SUCCESS" : "FAILED");
            } else {
                log.warn("Borrower phone number is empty for loan: {}", loans.getId());
            }
        } catch (Exception smsEx) {
            log.error("Error sending mandate creation SMS for loan: {}", loans.getId(), smsEx);
        }

        int reward = 0;
        if(loans.getSocietyFlatId() != null) {
            Optional<SocietyDetails> societyDetailsOptional = societyDetailsRepository.findByAdminId(loans.getLenderId());
            if(societyDetailsOptional.isPresent()) {
                SocietyDetails societyDetails = societyDetailsOptional.get();

                if(societyDetails.getTotalBudget() != null && societyDetails.getTotalBudget().compareTo(BigDecimal.ZERO) > 0) {

                    reward = calculateIncentive(societyDetails.getTotalBudget(), societyDetails.getUsedBudget(), societyDetails.getOnboardedUsers(),
                            societyDetails.getTotalFlats(), societyDetails.getMinReward(), societyDetails.getMaxReward());

                    if(reward > 0) {
                        InstallmentDiscount discount = InstallmentDiscount.builder()
                                .discountAmount((double) reward)
                                .installmentNumber(2)
                                .loanId(loans.getId())
                                .isApplied(Boolean.FALSE)  // first installment discount is applied on auth
                                .build();
                        installmentDiscountRepository.save(discount);

                        // updating usedBudget is moved to webhook logic when loan gets activated for first time
                       // BigDecimal usedBudget = societyDetails.getUsedBudget();
                       // usedBudget = usedBudget.add(BigDecimal.valueOf(reward));
                      //  societyDetails.setUsedBudget(usedBudget);
                        societyDetailsRepository.save(societyDetails);

                    }
                }
            }

        }


        // If it's a BBPS payment, set the bill category and utility bill attribute
        if (Boolean.TRUE.equals(request.getIsBbpsPayment())) {

            log.info("Setting up BBPS payment details for loan");

            // Set bill category if provided
            BillCategory billCategory = null;
            if (request.getBillCategoryId() != null) {
                 billCategory = billCategoryRepository.findById(request.getBillCategoryId())
                        .orElseThrow(() -> new RuntimeException("Bill category not found with id: " + request.getBillCategoryId()));
                loans.setBillCategory(billCategory);
                log.info("Set bill category: {}", billCategory.getName());
            }

            // Set utility bill attribute if provided
            UtilityBillAttribute utilityBillAttribute = null;
            if (request.getUtilityBillAttributeId() != null) {
                utilityBillAttribute = utilityBillAttributeRepository.findById(request.getUtilityBillAttributeId())
                        .orElseThrow(() -> new RuntimeException("Utility bill attribute not found with id: " + request.getUtilityBillAttributeId()));
                loans.setUtilityBillAttribute(utilityBillAttribute);
                log.info("Set utility bill attribute: {}", utilityBillAttribute.getBillerName());
            }

            utilityBillService.createUserUtilityBill(lenderId, loans.getId(),
                    Objects.requireNonNull(billCategory).getId(), Objects.requireNonNull(utilityBillAttribute).getId(),
                    request.getUtilityBillAttributeValues());
        }

        if(discountUtils.isMembershipDiscount(request.getDiscountCode())) {

            ObjectMapper objectMapper = new ObjectMapper();
            UserData userDataRes = objectMapper.readValue(lender.getData(), UserData.class);

            for (MembershipConfig config : userDataRes.getMembershipConfigs()) {
                if (config.getCode().equals(request.getMembershipCode())) {
                    for(DiscountDescription discountDescription : config.getDiscountDescriptionList()) {
                        if(discountDescription.getName().equals(request.getDiscountCode())) {
                            for (Integer key : discountDescription.getInstallmentDiscount().keySet()) {
                                Double value = discountDescription.getInstallmentDiscount().get(key);
                                if(value != null) {
                                    InstallmentDiscount discount = InstallmentDiscount.builder()
                                            .discountAmount(value)
                                            .installmentNumber(key)
                                            .loanId(loans.getId())
                                            .isApplied( key==1 ? Boolean.TRUE :  Boolean.FALSE)  // first installment discount is applied on auth
                                            .build();
                                    installmentDiscountRepository.save(discount);
                                }
                            }
                            break;
                        }
                    }
                    break;
                }
            }
        }

        return loans;
    }

    public Page<Loans> getLoansByParams(Long userId, Map<String, String> params, Boolean dashboard) {

        int pageNumber = Integer.parseInt(params.get("pageNumber"));
        int pageSize = Integer.parseInt(params.get("pageSize"));

        // Sort by dueDate ascending, then by createdAt ascending for null dueDates
        Sort sort = Sort.by(
//            Sort.Order.asc("dueDate").nullsLast(),
            Sort.Order.desc("createdAt")
        );

        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        List<String> statuses;
        if(params.get("status") != null) {
            // Support comma-separated status values
            String statusParam = params.get("status");
            statuses = Arrays.asList(statusParam.split(","));
        } else {
            statuses = Arrays.asList("ACTIVE", "CANCELLED", "FAILED", "PAUSED", "PAID", "SETTLED");
        }

        // Check if search parameter is provided
        String searchValue = params.get("search");
        
        // Check if isApproved parameter is provided
        // When isApproved=true is passed, we want to filter for unapproved loans
        // When isApproved is not passed, we set to false to show all loans
        Boolean filterByApproval = false;
        if (params.containsKey("isApproved")) {
            filterByApproval = Boolean.valueOf(params.get("isApproved"));
        }
        
        // Extract date parameters
        LocalDate setupStartDate = null;
        LocalDate setupEndDate = null;
        LocalDate dueStartDate = null;
        LocalDate dueEndDate = null;
        
        try {
            if (params.get("setupstartdate") != null && !params.get("setupstartdate").isEmpty()) {
                setupStartDate = LocalDate.parse(params.get("setupstartdate"));
            }
            if (params.get("setupenddate") != null && !params.get("setupenddate").isEmpty()) {
                setupEndDate = LocalDate.parse(params.get("setupenddate"));
            }
            if (params.get("duestartdate") != null && !params.get("duestartdate").isEmpty()) {
                dueStartDate = LocalDate.parse(params.get("duestartdate"));
            }
            if (params.get("dueenddate") != null && !params.get("dueenddate").isEmpty()) {
                dueEndDate = LocalDate.parse(params.get("dueenddate"));
            }
        } catch (Exception e) {
            log.warn("Error parsing date parameters: {}", e.getMessage());
        }
        
        log.info("getLoansByParams - userId: {}, params: {}", userId, params);
        
        // Use the Criteria Builder approach to avoid PostgreSQL parameter type issues
        // Convert single userId to List for compatibility with the existing method
        List<Long> userIds = Arrays.asList(userId);
        Page<Loans> loansPage = loansRepository.findLoansByUserIdsAndStatusesWithSearchCriteria(userIds, statuses, searchValue, 
            setupStartDate, setupEndDate, dueStartDate, dueEndDate, filterByApproval, pageable, dashboard);
        
        if(loansPage == null) {
            log.warn("Query returned null for userId: {}, search: '{}'", userId, searchValue);
            return null;
        }
        
        List<Loans> results = loansPage.getContent();
        log.info("Query returned {} loans", results.size());
        
        // Log detailed info about each loan to debug the search issue
//        for (int i = 0; i < Math.min(results.size(), 5); i++) { // Log first 5 results
//            Loans loan = results.get(i);
//            log.info("Loan {}: id={}, borrowerName='{}', borrowerPhone='{}', borrowerBusiness='{}', " +
//                     "lenderName='{}', lenderPhone='{}', lenderOwnerName='{}', lenderOwnerBusiness='{}', lenderOwnerPhone='{}'",
//                     i + 1, loan.getId(), loan.getBorrowerName(), loan.getBorrowerPhoneNumber(), loan.getBorrowerBusinessName(),
//                     loan.getLenderName(), loan.getLenderPhoneNumber(), loan.getLenderOwnerName(),
//                     loan.getLenderOwnerBusinessName(), loan.getLenderOwnerPhoneNumber());
//        }
        
        return loansPage;
    }

    public Page<Loans> getLoansByUserIds(List<Long> userIds, Map<String, String> params, boolean dashboard) {

        int pageNumber = Integer.parseInt(params.get("pageNumber"));
        int pageSize = Integer.parseInt(params.get("pageSize"));

// Sort by dueDate ascending, then by createdAt ascending for null dueDates
        Sort sort = Sort.by(
//                Sort.Order.asc("dueDate").nullsLast(),
                Sort.Order.desc("createdAt")
        );

        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        List<String> statuses;
        if(params.get("status") != null) {
            // Support comma-separated status values
            String statusParam = params.get("status");
            statuses = Arrays.asList(statusParam.split(","));
        } else {
            statuses = Arrays.asList("ACTIVE", "CANCELLED", "FAILED", "PAUSED", "PAID", "SETTLED");
        }

        // Check if search parameter is provided
        String searchValue = params.get("search");
        
        // Check if isApproved parameter is provided
        // When isApproved=true is passed, we want to filter for unapproved loans
        // When isApproved is not passed, we set to false to show all loans
        Boolean filterByApproval = false;
        if (params.containsKey("isApproved")) {
            filterByApproval = Boolean.valueOf(params.get("isApproved"));
        }
        
        // Extract date parameters
        LocalDate setupStartDate = null;
        LocalDate setupEndDate = null;
        LocalDate dueStartDate = null;
        LocalDate dueEndDate = null;
        
        try {
            if (params.get("setupstartdate") != null && !params.get("setupstartdate").isEmpty()) {
                setupStartDate = LocalDate.parse(params.get("setupstartdate"));
            }
            if (params.get("setupenddate") != null && !params.get("setupenddate").isEmpty()) {
                setupEndDate = LocalDate.parse(params.get("setupenddate"));
            }
            if (params.get("duestartdate") != null && !params.get("duestartdate").isEmpty()) {
                dueStartDate = LocalDate.parse(params.get("duestartdate"));
            }
            if (params.get("dueenddate") != null && !params.get("dueenddate").isEmpty()) {
                dueEndDate = LocalDate.parse(params.get("dueenddate"));
            }
        } catch (Exception e) {
            log.warn("Error parsing date parameters: {}", e.getMessage());
        }
        
        Page<Loans> loansPage;
        // Check if any date filters are provided
        boolean hasDateFilters = setupStartDate != null || setupEndDate != null || dueStartDate != null || dueEndDate != null;
        
        // Use the Criteria Builder approach to avoid PostgreSQL parameter type issues
        loansPage = loansRepository.findLoansByUserIdsAndStatusesWithSearchCriteria(userIds, statuses, searchValue, 
            setupStartDate, setupEndDate, dueStartDate, dueEndDate, filterByApproval, pageable, dashboard);

        
        if(loansPage == null)
            return null;
        return loansPage;
    }

    public Optional<Loans> getLoansById(Long loanId) {
        return loansRepository.findById(loanId);
    }

    public Optional<Loans> getLoansByLocId(Long locId) {
        return loansRepository.findByLocId(locId);
    }

    public Optional<Loans> getLoansBySubRefId(Integer subRefId) {
        return loansRepository.findBySubRefId(subRefId);
    }

    public Optional<Loans> getLoanByKey(String key) {
        return loansRepository.findByKey(key);
    }

    public Optional<Loans> getLoansByDecentroMandateId(String decentroMandateId) {
        return loansRepository.findByDecentroMandateId(decentroMandateId);
    }

    public Page<UserDto> getRecentCollectUsers(Long lenderId, Pageable pageable) {
        Page<Long> borrowerIdsPage = loansRepository.findDistinctBorrowerIdsByLenderId(lenderId, pageable);
        List<Long> borrowerIds = borrowerIdsPage.getContent();
        
        // Fetch all latest loans for these borrowers in a single query
        List<Loans> latestLoans = loansRepository.findLatestLoansByLenderAndBorrowers(lenderId, borrowerIds);

        log.info("latest loans size in recent users flow : {}", latestLoans.size());

        // Create a map of borrowerId -> borrowerBusinessName for O(1) lookup
        // Filter out loans with null borrowerBusinessName to avoid NullPointerException
        Map<Long, String> borrowerBusinessMap = latestLoans.stream()
                .filter(loan -> loan.getBorrowerBusinessName() != null)
                .collect(Collectors.toMap(
                    Loans::getBorrowerId,
                    Loans::getBorrowerBusinessName,
                    (existing, replacement) -> existing // Keep first value if duplicate
                ));
        
        List<UserDto> userDtos = new ArrayList<>();
        for (Long borrowerId : borrowerIds) {
            userRepository.findById(borrowerId).ifPresent(user -> {
                UserDto userDto = mapToUserDtoMinimum(user);
                
                // Set borrowerBusinessName from map - O(1) lookup
                String businessName = borrowerBusinessMap.get(borrowerId);
                if (StringUtils.isNotEmpty(businessName)) {
                    userDto.setBorrowerBusinessName(businessName);
                }
                
                userDtos.add(userDto);
            });
        }
        return new PageImpl<>(userDtos, pageable, borrowerIdsPage.getTotalElements());
    }

    public Page<UserDto> getRecentTransactionUsers(Long loggedInUserId, Pageable pageable, Map<String, String> params) {
        log.info("getRecentTransactionUsers - loggedInUserId: {}, page: {}, size: {}, sort: {}, params: {}", 
            loggedInUserId, pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort(), params);
        
        // Determine effective lenderId - use ownerId if user is not owner, otherwise use userId
        User loggedInUser = userRepository.findById(loggedInUserId).orElse(null);
        if (loggedInUser == null) {
            return Page.empty(pageable);
        }

        Long effectiveLenderId;
        if (loggedInUser.getIsOwner() != null && loggedInUser.getIsOwner()) {
            effectiveLenderId = loggedInUserId;
        } else {
            effectiveLenderId = loggedInUser.getOwnerId();
            if (effectiveLenderId == null) {
                effectiveLenderId = loggedInUserId; // Fallback to logged in user
            }
        }

        // Get recent LenderUserMapping entries ordered by creation date
        Pageable lenderUserMappingPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), 
            Sort.by(Sort.Direction.DESC, "createdAt"));
        
        // Check if search parameter is provided
        String searchValue = params.get("search");
        Page<LenderUserMapping> mappingsPage;
        
        if (StringUtils.isNotBlank(searchValue)) {
            // Use search functionality if search value is provided
            mappingsPage = lenderUserMappingRepository.findByLenderIdWithSearch(effectiveLenderId, searchValue, lenderUserMappingPageable);
        } else {
            // Use regular pagination without search
            mappingsPage = lenderUserMappingRepository.findByLenderIdWithPagination(effectiveLenderId, lenderUserMappingPageable);
        }
        
        List<UserDto> userDtos = new ArrayList<>();
        for (LenderUserMapping mapping : mappingsPage.getContent()) {
            if(mapping.getBorrowerId() != null) {
                userRepository.findById(mapping.getBorrowerId()).ifPresent(user -> {
                    UserDto userDto = mapToUserDtoMinimum(user);

                    // Set business name from mapping - use borrowerBusinessName if available, otherwise borrowerOwnBusinessName
                    String businessName = StringUtils.isNotEmpty(mapping.getBorrowerBusinessName()) ?
                            mapping.getBorrowerBusinessName() : mapping.getBorrowerOwnBusinessName();
                    if (StringUtils.isNotEmpty(businessName)) {
                        userDto.setBorrowerBusinessName(businessName);
                    }

                    userDto.setTenor(mapping.getTenor());
                    userDto.setInstallments(mapping.getInstallments());
                    userDto.setPayAfter(mapping.getPayAfter());
                    userDto.setLenderUserMappingId(mapping.getId());

                    userDtos.add(userDto);
                });
            } else {
                UserDto userDto = UserDto.builder()
                        .borrowerBusinessName(mapping.getBorrowerBusinessName())
                        .build();

                // Set business name from mapping - use borrowerBusinessName if available, otherwise borrowerOwnBusinessName
                String businessName = StringUtils.isNotEmpty(mapping.getBorrowerBusinessName()) ?
                        mapping.getBorrowerBusinessName() : mapping.getBorrowerOwnBusinessName();
                if (StringUtils.isNotEmpty(businessName)) {
                    userDto.setBorrowerBusinessName(businessName);
                }
                userDto.setTenor(mapping.getTenor());
                userDto.setInstallments(mapping.getInstallments());
                userDto.setPayAfter(mapping.getPayAfter());
                userDto.setLenderUserMappingId(mapping.getId());
                userDtos.add(userDto);
            }


        }
        
        return new PageImpl<>(userDtos, pageable, mappingsPage.getTotalElements());
    }

    private UserDto mapToUserDtoMinimum(User user) {
        return UserDto.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .userName(user.getUserName())
                .phoneNumber(user.getPhoneNumber())
                .build();
    }

    public static LoanApprovalDto mapToLoanApprovalDto(LoanApproval loanApproval) {
        if (loanApproval == null) {
            return null;
        }
        
        return LoanApprovalDto.builder()
                .id(loanApproval.getId())
                .loanId(loanApproval.getLoanId())
                .isApproved(loanApproval.getIsApproved())
                .lastApprovalDate(loanApproval.getLastApprovalDate())
                .context(loanApproval.getContext())
                .remarks(loanApproval.getRemarks())
                .isProcessed(loanApproval.getIsProcessed())
                .createdAt(loanApproval.getCreatedAt())
                .updatedAt(loanApproval.getUpdatedAt())
                .version(loanApproval.getVersion())
                .build();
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


        // Ensure we don't exceed budget
//        BigDecimal maxPossibleReward = remainingBudget.divide(BigDecimal.valueOf(totalFlats - onboardedUsers + 1), RoundingMode.HALF_UP);

        BigDecimal maxPossibleReward = remainingBudget.multiply(BigDecimal.valueOf(0.1)); // Max 10% of remaining budget


        return reward.min(maxPossibleReward).intValue();
    }

}
