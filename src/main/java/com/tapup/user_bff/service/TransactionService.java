package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.app_enum.*;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CancelTransactionResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewLinkAuthResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewQRAuthResponse;
import com.tapup.user_bff.dto.request.CancelTransactionRequest;
import com.tapup.user_bff.dto.request.CashClosureRequest;
import com.tapup.user_bff.app_enum.ACTION;
import com.tapup.user_bff.dto.response.GetTransactionsResponse;
import com.tapup.user_bff.dto.response.TransactionDetailResponse;
import com.tapup.user_bff.dto.transaction.RepaymentDto;
import com.tapup.user_bff.dto.transaction.TransactionDto;
import com.tapup.user_bff.dto.decentro.response.DecentroMandateResponse;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.repository.CashPaymentRepository;
import com.tapup.user_bff.repository.DecentroTrackerRepository;
import com.tapup.user_bff.repository.LoanApprovalRepository;
import com.tapup.user_bff.repository.SettlementRepository;
import com.tapup.user_bff.repository.SocietyFlatsRepository;
import com.tapup.user_bff.security.security_enum.UserRole;
import com.tapup.user_bff.service.SmsService;
import com.tapup.user_bff.utils.EmailService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

import com.tapup.user_bff.dto.user.UserDto;

@Slf4j
@Service
public class TransactionService {

    private final UserService userService;

    private final LineOfCreditService lineOfCreditService;
    private final LoanService loanService;
    private final RepaymentScheduleService repaymentScheduleService;
    private final CashPaymentRepository cashPaymentRepository;
    private final LoansStagesService loansStagesService;
    private final SubscriptionDetailsService subscriptionDetailsService;
    private final EmailService emailService;
    private final SocietyFlatsRepository societyFlatsRepository;
    private final SettlementRepository settlementRepository;
    private final UserBonusService userBonusService;
    private final DecentroTrackerRepository decentroTrackerRepository;
    private final LoanApprovalRepository loanApprovalRepository;
    private final SmsService smsService;
    private final FirebaseNotificationService firebaseNotificationService;

    @Autowired
    private HttpSession session;

    private final HttpService httpService;

    @Value("${cashfree.client.id}")
    private String cashFreeClientId;

    @Value("${cashfree.client.secret}")
    private String cashFreeClientSecret;

    @Value("${cashfree.cancelsubscription.new.url}")
    private String cancelSubscriptionUrl;

    @Autowired
    public TransactionService(UserService userService, LineOfCreditService lineOfCreditService,
                              LoanService loanService, RepaymentScheduleService repaymentScheduleService,
                              CashPaymentRepository cashPaymentRepository, LoansStagesService loansStagesService,
                              HttpService httpService, SubscriptionDetailsService subscriptionDetailsService, EmailService emailService, SocietyFlatsRepository societyFlatsRepository,
                              SettlementRepository settlementRepository, UserBonusService userBonusService, DecentroTrackerRepository decentroTrackerRepository, LoanApprovalRepository loanApprovalRepository, SmsService smsService, FirebaseNotificationService firebaseNotificationService) {
        this.userService = userService;
        this.lineOfCreditService = lineOfCreditService;
        this.loanService = loanService;
        this.repaymentScheduleService = repaymentScheduleService;
        this.cashPaymentRepository = cashPaymentRepository;
        this.loansStagesService = loansStagesService;
        this.httpService = httpService;
        this.subscriptionDetailsService = subscriptionDetailsService;
        this.emailService = emailService;
        this.societyFlatsRepository = societyFlatsRepository;
        this.settlementRepository = settlementRepository;
        this.userBonusService = userBonusService;
        this.decentroTrackerRepository = decentroTrackerRepository;
        this.loanApprovalRepository = loanApprovalRepository;
        this.smsService = smsService;
        this.firebaseNotificationService = firebaseNotificationService;
    }


    public TransactionDetailResponse getTransactionDetailsByKey(String key) throws ApplicationException, JsonProcessingException {
        Optional<Loans> optionalLoans = loanService.getLoanByKey(key);
        if(optionalLoans.isEmpty())
            throw new ApplicationException("Transaction not found", HttpStatus.BAD_REQUEST);

        return getTransactionDetail(null, optionalLoans.get().getId());
    }

    public TransactionDetailResponse getTransactionDetail(Long loggedInUserId, Long loanId) throws ApplicationException, JsonProcessingException {

        ObjectMapper objectMapper = new ObjectMapper();
        Optional<Loans> optionalLoans = loanService.getLoansById(loanId);


        if(optionalLoans.isEmpty())
            throw new ApplicationException("Transaction not found", HttpStatus.BAD_REQUEST);

        Loans loan = optionalLoans.get();

        User lender = userService.findById(loan.getLenderId());

        User borrower = userService.findById(loan.getBorrowerId());
        User parentLenderObject = null;


        // Global list to track all user IDs involved in transactions
        List<Long> allLenderUserIds = new ArrayList<>();
        if (lender.getIsOwner() != null && lender.getIsOwner()) {
            // User is an owner, fetch all users where ownerId is current userId
            List<User> ownedUsers = userService.findByOwnerId(lender.getId());
            log.info("Lender User {} is an owner with {} owned users", lender.getId(), ownedUsers.size());

            // Collect all user IDs (owner + owned users)
            allLenderUserIds.add(lender.getId()); // Include owner's own transactions
            ownedUsers.forEach(ownedUser -> allLenderUserIds.add(ownedUser.getId()));
        } else {
            // User is not an owner, check if user has an ownerId
            if (lender.getOwnerId() != null) {
                // User is owned by someone, fetch all users under the same owner
                List<User> siblingUsers = userService.findByOwnerId(lender.getOwnerId());
                log.info("Lender User {} is owned by {}, found {} sibling users", lender.getId(), lender.getOwnerId(), siblingUsers.size());

                // Collect all user IDs (owner + all owned users including current user)
                allLenderUserIds.add(lender.getOwnerId()); // Include owner's transactions
                siblingUsers.forEach(siblingUser -> allLenderUserIds.add(siblingUser.getId()));
            } else {
                // User is independent (no owner), use existing logic
                allLenderUserIds.add(lender.getId()); // Only include current user
            }
        }


        // Global list to track all user IDs involved in transactions
        List<Long> allBorrowerUserIds = new ArrayList<>();
        if (borrower.getIsOwner() != null && borrower.getIsOwner()) {
            // User is an owner, fetch all users where ownerId is current userId
            List<User> ownedUsers = userService.findByOwnerId(borrower.getId());
            log.info("Borrower User {} is an owner with {} owned users", borrower.getId(), ownedUsers.size());

            // Collect all user IDs (owner + owned users)
            allBorrowerUserIds.add(borrower.getId()); // Include owner's own transactions
            ownedUsers.forEach(ownedUser -> allBorrowerUserIds.add(ownedUser.getId()));
        } else {
            // User is not an owner, check if user has an ownerId
            if (borrower.getOwnerId() != null) {
                // User is owned by someone, fetch all users under the same owner
                List<User> siblingUsers = userService.findByOwnerId(borrower.getOwnerId());
                log.info("Borrower User {} is owned by {}, found {} sibling users", borrower.getId(), borrower.getOwnerId(), siblingUsers.size());

                // Collect all user IDs (owner + all owned users including current user)
                allBorrowerUserIds.add(borrower.getOwnerId()); // Include owner's transactions
                siblingUsers.forEach(siblingUser -> allBorrowerUserIds.add(siblingUser.getId()));
            } else {
                // User is independent (no owner), use existing logic
                allBorrowerUserIds.add(borrower.getId()); // Only include current user
            }
        }

        // Security check: Ensure logged-in user is authorized to view this transaction
        if (!allLenderUserIds.contains(loggedInUserId) && !allBorrowerUserIds.contains(loggedInUserId)) {
            throw new ApplicationException("Transaction not found", HttpStatus.BAD_REQUEST);
        }


        String lenderName = lender.getFirstName();

        if(!StringUtils.isEmpty(lender.getLastName()))
            lenderName = lenderName + " " + lender.getLastName();

        if(StringUtils.isEmpty(lenderName))
            lenderName = lender.getPhoneNumber();



        String borrowerName = borrower.getFirstName();

        if(!StringUtils.isEmpty(borrower.getLastName()))
            borrowerName = borrowerName + " " + borrower.getLastName();

        if(StringUtils.isEmpty(borrowerName))
            borrowerName = borrower.getPhoneNumber();


        TransactionDto transactionDto = TransactionDto.builder()
                .loanId(loan.getId())
                .deliveryDate(loan.getDeliveryDate())
                .amount(loan.getLoanAmount())
                .dailyPayAmount(loan.getDailyPayAmount())
                .paidAmount(BigDecimal.ZERO)
                .pendingAmount(BigDecimal.ZERO)
                .status(loan.getStatus())
                .tenure(loan.getTenure())
                .userId(loan.getLenderId())
                .collectionBy(lenderName)
                .phoneNumber(lender.getPhoneNumber())
                .lenderPhoneNumber(lender.getPhoneNumber())
                .lenderOwnBusinessName(lender.getBusinessName())
                .borrowerPhoneNumber(borrower.getPhoneNumber())
                .borrowerOwnBusinessName(borrower.getBusinessName())
                .isPostPaid(loan.getIsPostPaid())
                .key(loan.getKey())
                .statusText(loan.getStatus())
                .createdOn(loan.getCreatedAt())
                .updatedOn(loan.getUpdatedAt())
                .userCategory(lender.getCategory())
                .borrowerBusinessName(loan.getBorrowerBusinessName())
                .lenderRemarks(loan.getLenderRemarks())
                .finalPaymentDate(loan.getFinalPaymentDate())
                .build();

        if(lender.getIsOwner() != null && lender.getIsOwner()) {
            transactionDto.setName(lenderName);
            transactionDto.setLenderBankAccountNo(lender.getBeneficiaryAccountNumber());
        }
        else if(lender.getOwnerId() != null) {
            parentLenderObject= userService.findById(lender.getOwnerId());

            lenderName = parentLenderObject.getFirstName();
            if(!StringUtils.isEmpty(parentLenderObject.getLastName()))
                lenderName = lenderName + " " + parentLenderObject.getLastName();

            transactionDto.setName(lenderName);
            transactionDto.setOwnerId(parentLenderObject.getId());
            transactionDto.setLenderBankAccountNo(parentLenderObject.getBeneficiaryAccountNumber());
           // transactionDto.setLenderPhoneNumber(parentLenderObject.getPhoneNumber());

        }

        transactionDto.setLenderName(lenderName);
        transactionDto.setBorrowerName(borrowerName);

        if(loggedInUserId != null ) {
            if (loggedInUserId.equals(loan.getBorrowerId())) {
                transactionDto.setReceive(Boolean.FALSE);
                transactionDto.setUserId(loan.getLenderId());
            } else if (loggedInUserId.equals(loan.getLenderId()) || (parentLenderObject != null && parentLenderObject.getId().equals(lender.getOwnerId()))) {
                transactionDto.setReceive(Boolean.TRUE);
                transactionDto.setUserId(loan.getBorrowerId());
            }
        }

        if(!StringUtils.isEmpty(loan.getLinkAuthData())) {
            NewLinkAuthResponse.DataDetails customObject = objectMapper.readValue(loan.getLinkAuthData(), NewLinkAuthResponse.DataDetails.class);
            transactionDto.setLinkAuthData(customObject);
        }

        if(!StringUtils.isEmpty(loan.getQrAuthData())) {
            NewQRAuthResponse.DataPayload customObject = objectMapper.readValue(loan.getQrAuthData(), NewQRAuthResponse.DataPayload.class);
            transactionDto.setQrAuthData(customObject);
        }

        List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loanId);
        List<RepaymentDto> repaymentDtos = new ArrayList<>();

        BigDecimal totalDiscount = BigDecimal.ZERO;

        String discountText = "This will be adjusted in ## Maintenance payment";

        for(RepaymentSchedule obj : repaymentSchedules) {

            // Skipping the return of token payment of 1 rupees
            if(obj.getIsTokenPayment() != null && obj.getIsTokenPayment() == Boolean.TRUE)
                continue;

            RepaymentDto repaymentDto = RepaymentDto.builder()
                    .repaymentId(obj.getId())
                    .repaymentAmountExpected(obj.getRepaymentAmountExpected())
                    .repaymentDateExpected(obj.getRepaymentDateExpected())
                    .updatedDateExpected(obj.getUpdatedDateExpected())
                    .discountAmount(obj.getDiscount())
                    .status(obj.getStatus())
                    .bankSettlementDate(obj.getSettlementDate())
                    .bankTrxId(obj.getSettlementReference())
                    .build();

            if(repaymentDto.getDiscountAmount() != null && repaymentDto.getDiscountAmount().intValue() != 0) {
                totalDiscount = totalDiscount.add(repaymentDto.getDiscountAmount());
                String monthName = obj.getUpdatedDateExpected().format(DateTimeFormatter.ofPattern("MMMM"));
                discountText = discountText.replace("##", monthName);
            }

            if(obj.getStatus().equals(RepaymentStatus.INITIATED.name()) && obj.getRetryCount() > 0) {
                String remarksHeader = "Payment Failed";
                repaymentDto.setRemarksHeader(remarksHeader);
                String remarks = "Transaction got failed from Bank " + obj.getRetryCount() + " times. Payment will be re-tried on ";
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM");
                String formattedDate = obj.getUpdatedDateExpected().format(formatter);
                remarks = remarks + formattedDate;
                remarks = remarks + ". Please contact the customer.";
                repaymentDto.setRemarks(remarks);
            }

            if(obj.getStatus().equals(RepaymentStatus.FAILED.name())) {
                String remarksHeader = "Payment Failed";
                repaymentDto.setRemarksHeader(remarksHeader);
                String remarks = "Transaction got failed from Bank.Payment will be re-tried on ";
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM");
                String formattedDate = obj.getUpdatedDateExpected().format(formatter);
                remarks = remarks + formattedDate;
                repaymentDto.setRemarks(remarks);
            }

            if(obj.getStatus().equals(RepaymentStatus.PAUSED.name())) {
                String remarksHeader = "Payment Paused";
                repaymentDto.setRemarksHeader(remarksHeader);
                String remarks = "Merchant has paused.Payment will be re-tried on ";
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM");
                String formattedDate = obj.getUpdatedDateExpected().format(formatter);
                remarks = remarks + formattedDate;
                remarks = remarks + ". Please contact the customer.";
                repaymentDto.setRemarks(remarks);
            }

            // Convert to BigDecimal
            BigDecimal repaymentAmountExpected = repaymentDto.getRepaymentAmountExpected();
            repaymentAmountExpected = repaymentAmountExpected.setScale(2, RoundingMode.HALF_UP);

            if(repaymentDto.getStatus().equalsIgnoreCase(RepaymentStatus.PAID.name()) || repaymentDto.getStatus().equalsIgnoreCase(RepaymentStatus.SETTLED.name()))
                transactionDto.setPaidAmount(transactionDto.getPaidAmount().add(repaymentAmountExpected));
            else
                transactionDto.setPendingAmount(transactionDto.getPendingAmount().add(repaymentAmountExpected));


           // log.info("transaction dto pending amount : {} - {} ", repaymentDto.getRepaymentAmountExpected(), transactionDto.getPendingAmount());

            repaymentDtos.add(repaymentDto);
        }

        Collections.sort(repaymentDtos);

        transactionDto.setPayments(repaymentDtos);
        transactionDto.setTotalDiscount(totalDiscount);

        if(discountText.contains("##"))
            discountText = "";

        transactionDto.setDiscountText(discountText);

        return TransactionDetailResponse.builder()
                .transaction(transactionDto)
                .build();
    }

    public GetTransactionsResponse getTransactionsResponse(Long userId, Map<String, String> params) throws ApplicationException {

        User user = userService.findById(userId);
        if(user == null)
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);

        // Global list to track all user IDs involved in transactions
        List<Long> allUserIds = new ArrayList<>();
        
        // Check if user is owner and fetch loans for all users under this owner
        List<Loans> loans;
        Page<Loans> loansPage = Page.empty();
        if (user.getIsOwner() != null && user.getIsOwner()) {
            // User is an owner, fetch all users where ownerId is current userId
            List<User> ownedUsers = userService.findByOwnerId(userId);
            log.info("User {} is an owner with {} owned users", userId, ownedUsers.size());
            
            // Collect all user IDs (owner + owned users)
            allUserIds.add(userId); // Include owner's own transactions
            ownedUsers.forEach(ownedUser -> allUserIds.add(ownedUser.getId()));
            
            // Get loans for all these users in a single efficient query
            loansPage = loanService.getLoansByUserIds(allUserIds, params, Boolean.FALSE);
            loans = loansPage.getContent();
            log.info("Fetched {} loans for owner and owned users", loans.size());
        } else {
            // User is not an owner, check if user has an ownerId
            if (user.getOwnerId() != null &&
                    (user.getUserRole().equals(UserRole.MANAGER) || user.getUserRole().equals(UserRole.ADMIN))) {
                // User is owned by someone, fetch all users under the same owner
                List<User> siblingUsers = userService.findByOwnerId(user.getOwnerId());
                log.info("User {} is owned by {}, found {} sibling users", userId, user.getOwnerId(), siblingUsers.size());
                
                // Collect all user IDs (owner + all owned users including current user)
                allUserIds.add(user.getOwnerId()); // Include owner's transactions
                siblingUsers.forEach(siblingUser -> allUserIds.add(siblingUser.getId()));
                
                // Get loans for all these users in a single efficient query
                loansPage = loanService.getLoansByUserIds(allUserIds, params, Boolean.FALSE);
                loans = loansPage.getContent();
                log.info("Fetched {} loans for owner and all owned users", loans.size());
            } else {
                // User is independent (no owner), use existing logic
                allUserIds.add(userId); // Only include current user
                loansPage = loanService.getLoansByParams(userId, params, Boolean.FALSE);
                loans = loansPage.getContent();
            }
        }


        Set<Long> userIds = new HashSet<>();
        Map<Long, String> userNameMap = new HashMap<>();
        List<TransactionDto> transactionDtos = new ArrayList<>();

        Map<Long, User> borrowerMap = new HashMap<>();
        Map<Long, User> lenderMap = new HashMap<>();
        Map<Long, User> lenderOwnerMap = new HashMap<>();

        for(Loans loan : loans) {

            User lender = null;
            User borrower = null;
            User lenderOwner = null;

            if(lenderMap.get(loan.getLenderId()) != null)
                lender = lenderMap.get(loan.getLenderId());
            else {
                lender = userService.findById(loan.getLenderId());
                lenderMap.put(loan.getLenderId(), lender);
            }

            if(borrowerMap.get(loan.getBorrowerId()) != null)
                borrower = borrowerMap.get(loan.getBorrowerId());
            else {
                borrower = userService.findById(loan.getBorrowerId());
                borrowerMap.put(loan.getBorrowerId(), borrower);
            }

            if(lender.getOwnerId() != null) {
                if(lenderOwnerMap.get(lender.getOwnerId()) != null) {
                    lenderOwner = lenderOwnerMap.get(lender.getOwnerId());
                } else {
                    lenderOwner = userService.findById(lender.getOwnerId());
                    lenderOwnerMap.put(lender.getOwnerId(), lenderOwner);
                }
            }
            
            String lenderName = lender.getFirstName();

            if(!StringUtils.isEmpty(lender.getLastName()))
                lenderName = lenderName + " " + lender.getLastName();

            if(StringUtils.isEmpty(lenderName))
                lenderName = lender.getPhoneNumber();



            String borrowerName = borrower.getFirstName();

            if(!StringUtils.isEmpty(borrower.getLastName()))
                borrowerName = borrowerName + " " + borrower.getLastName();

            if(StringUtils.isEmpty(borrowerName))
                borrowerName = borrower.getPhoneNumber();


            TransactionDto transactionDto = TransactionDto.builder()
                    .loanId(loan.getId())
                    .deliveryDate(loan.getDeliveryDate())
                    .amount(loan.getLoanAmount())
                    .dailyPayAmount(loan.getDailyPayAmount())
                    .paidAmount(BigDecimal.ZERO)
                    .pendingAmount(BigDecimal.ZERO)
                    .status(loan.getStatus())
                    .tenure(loan.getTenure())
                    .userId(loan.getLenderId())
                    .borrowerId(borrower.getId())
                    .collectionBy(lenderName)
                    .phoneNumber(lender.getPhoneNumber())
                    .lenderPhoneNumber(lender.getPhoneNumber())
                    .lenderOwnBusinessName(lender.getBusinessName())
                    .borrowerPhoneNumber(borrower.getPhoneNumber())
                    .borrowerOwnBusinessName(borrower.getBusinessName())
                    .isPostPaid(loan.getIsPostPaid())
                    .key(loan.getKey())
                    .statusText(loan.getStatus())
                    .createdOn(loan.getCreatedAt())
                    .updatedOn(loan.getUpdatedAt())
                    .userCategory(lender.getCategory())
                    .borrowerBusinessName(loan.getBorrowerBusinessName())
                    .lenderRemarks(loan.getLenderRemarks())
                    .finalPaymentDate(loan.getFinalPaymentDate())
                    .partyCode(loan.getPartyCode())
                    .latitude(loan.getLatitude())
                    .longitude(loan.getLongitude())
                    .reviewedAt(loan.getReviewedAt())
                    .build();

            if(lender.getIsOwner() != null && lender.getIsOwner()) {
                transactionDto.setName(lenderName);
                transactionDto.setLenderBankAccountNo(lender.getBeneficiaryAccountNumber());
            }
            else if(lender.getOwnerId() != null) {
                User parentLenderObject = userService.findById(lender.getOwnerId());

                lenderName = parentLenderObject.getFirstName();
                if(!StringUtils.isEmpty(parentLenderObject.getLastName()))
                    lenderName = lenderName + " " + parentLenderObject.getLastName();

                transactionDto.setName(lenderName);
                transactionDto.setOwnerId(parentLenderObject.getId());
                transactionDto.setLenderBankAccountNo(lender.getBeneficiaryAccountNumber());
                //transactionDto.setLenderPhoneNumber(parentLenderObject.getPhoneNumber());

            }

            transactionDto.setLenderName(lenderName);
            transactionDto.setBorrowerName(borrowerName);


            transactionDto.setDueDate(loan.getDueDate());
            transactionDto.setDeliveryDate(loan.getDeliveryDate());

            if(userId.equals(loan.getBorrowerId())) {
                transactionDto.setReceive(Boolean.FALSE);
                userIds.add(loan.getLenderId());
                transactionDto.setUserId(loan.getLenderId());
            }
            else if(userId.equals(loan.getLenderId()) || (lenderOwner != null && lenderOwner.getId().equals(lender.getOwnerId()))) {
                transactionDto.setReceive(Boolean.TRUE);
                userIds.add(loan.getBorrowerId());
                transactionDto.setUserId(loan.getBorrowerId());
            }

            transactionDtos.add(transactionDto);
        }

//        List<User> users = userService.getUsersByUserIds(userIds);
//        for(User obj : users) {
//            String name = "";
//            if(!StringUtils.isEmpty(obj.getFirstName()))
//                name = obj.getFirstName();
//            if(!StringUtils.isEmpty(obj.getLastName()))
//                name = name + " " + obj.getLastName();
//
//            if(StringUtils.isEmpty(name))
//                name = obj.getPhoneNumber();
//
//            userNameMap.put(obj.getId(), name);
//        }
//
//        for(TransactionDto transactionDto : transactionDtos) {
//            transactionDto.setName(userNameMap.get(transactionDto.getUserId()));
//        }

        List<String> payments = Arrays.asList("ACTIVE", "INITIATED", "FAILED","CANCELLED","PAUSED","EXPIRED");
        List<String> newPaymentParams = Arrays.asList("ACTIVE","INITIATED","FAILED","PAUSED");
        BigDecimal payAmount = repaymentScheduleService.aggregatePendingPayAmount(allUserIds, newPaymentParams);
        BigDecimal receiveAmount = repaymentScheduleService.aggregatePendingReceiveAmount(allUserIds, newPaymentParams);

        log.info("payAmount : {} ", payAmount);

//        BigDecimal payAmountDecimal = BigDecimal.ZERO;

//        if(payAmount != null && payAmount != 0D) {
//            payAmountDecimal = BigDecimal.valueOf(payAmount);
//            payAmountDecimal = payAmountDecimal.setScale(2, RoundingMode.HALF_UP);
//        }

//        BigDecimal receiveAmountDecimal = BigDecimal.ZERO;

//        if(receiveAmount != null && receiveAmount != 0) {
//            receiveAmountDecimal = BigDecimal.valueOf(receiveAmount);
//            receiveAmountDecimal = receiveAmountDecimal.setScale(2, RoundingMode.HALF_UP);
//        }

        return GetTransactionsResponse.builder()
                .payAmount(payAmount)
                .receiveAmount(receiveAmount)
                .transactionDtos(transactionDtos)
                .totalElements(loansPage != null ? loansPage.getTotalElements() : 0L)
                .build();
    }

    public CancelTransactionResponse cancelTransaction(CancelTransactionRequest request) throws ApplicationException {
        Optional<Loans> optionalLoans = loanService.getLoansById(request.getLoanId());

        if(optionalLoans.isEmpty())
            throw new ApplicationException("Transaction not found.", HttpStatus.BAD_REQUEST);


        Loans loan = optionalLoans.get();

        if(loan.getStatus().equals(LoanStatus.PAID.name()))
            throw new ApplicationException("Cannot Cancel, already paid.", HttpStatus.BAD_REQUEST);

        List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

        for(RepaymentSchedule schedule : repaymentSchedules) {

            if(schedule.getStatus().equals(RepaymentStatus.ACTIVE.name())
                    || schedule.getStatus().equals(RepaymentStatus.INITIATED.name())
                    || schedule.getStatus().equals(RepaymentStatus.FAILED.name())
                    || schedule.getStatus().equals(RepaymentStatus.CANCELLED.name())
                    || schedule.getStatus().equals(RepaymentStatus.PAUSED.name())
                    || schedule.getStatus().equals(RepaymentStatus.EXPIRED.name())) {

                schedule.setStatus(RepaymentStatus.CANCELLED.name());
                schedule.setRemarks(RemarksEnum.CANCELLED_BY_USER.name());
                repaymentScheduleService.saveRepaymentScheduleObj(schedule);
            }
        }
        loan.setStatus(LoanStatus.CANCELLED.name());
        loanService.saveLoansObj(loan);
        loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

        CancelTransactionResponse res = CancelTransactionResponse.builder().status("SUCCESS").build();
        try {
            if(loan.getPartner().name().equals(PartnerEnum.CASHFREE.name()))
                res =subscriptionDetailsService.cancelCashFreeSubscription(loan.getSubRefId().toString());
            if(loan.getPartner().name().equals(PartnerEnum.DECENTRO.name()))
                subscriptionDetailsService.cancelDecentroSubscription(loan.getDecentroMandateId(), loan.getId());
        } catch (ApplicationException ex) {
            res.setStatus("FAILED");
            log.error("Error occurred during cancellation of subscription ", ex);
        }
        return res;

    }

    public Loans settleTransactionByCash(CashClosureRequest request, Long userId) throws ApplicationException {
        Optional<Loans> optionalLoans = loanService.getLoansById(request.getLoanId());

        if(optionalLoans.isEmpty())
            throw new ApplicationException("Transaction not found", HttpStatus.BAD_REQUEST);

        Loans loan = optionalLoans.get();

        // Check if current user is the borrower - borrowers cannot settle their own loans
        if (userId.equals(loan.getBorrowerId())) {
            // Fetch lender details to provide lender name in error message
            User lender = userService.findById(loan.getLenderId());
            String lenderName = "the lender";
            if (lender != null) {
                String firstName = StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName().trim() : "";
                String lastName = StringUtils.isNotEmpty(lender.getLastName()) ? " " + lender.getLastName() : "";
                lenderName = (firstName + lastName).trim();
                if (StringUtils.isEmpty(lenderName) && StringUtils.isNotEmpty(lender.getBusinessName())) {
                    lenderName = lender.getBusinessName();
                }
                if (StringUtils.isEmpty(lenderName)) {
                    lenderName = "the lender";
                }
            }
            throw new ApplicationException("Please contact " + lenderName + " to cancel", HttpStatus.BAD_REQUEST);
        }


        List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

        for(RepaymentSchedule schedule : repaymentSchedules) {

            if(schedule.getStatus().equals(RepaymentStatus.ACTIVE.name())
                    || schedule.getStatus().equals(RepaymentStatus.INITIATED.name())
                    || schedule.getStatus().equals(RepaymentStatus.FAILED.name())
                    || schedule.getStatus().equals(RepaymentStatus.CANCELLED.name())
                    || schedule.getStatus().equals(RepaymentStatus.PAUSED.name())
                    || schedule.getStatus().equals(RepaymentStatus.EXPIRED.name())) {

                LocalDate today = LocalDate.now();

                schedule.setStatus(RepaymentStatus.CANCELLED.name());
                schedule.setRepaymentAmountPaid(schedule.getRepaymentAmountExpected());
                schedule.setRepaymentDatePaid(today);



                schedule.setRemarks(RemarksEnum.PAID_BY_CASH.name());
                repaymentScheduleService.saveRepaymentScheduleObj(schedule);

                CashPayment cashPayment = CashPayment.builder()
                        .loanId(loan.getId())
                        .repaymentScheduleId(schedule.getId())
                        .cashAmountPaid(schedule.getRepaymentAmountExpected())
                        .status(RepaymentStatus.PAID.name())
                        .build();

                cashPaymentRepository.save(cashPayment);
                userBonusService.updateUserBonusStatusByLoanId(loan.getId(), BonusStatus.CANCELLED);

            }
        }

        loan.setStatus(LoanStatus.CANCELLED.name());
        loan.setDueDate(LocalDate.now());
        loan.setIsCashClosure(Boolean.TRUE);
        loanService.saveLoansObj(loan);
        loansStagesService.createLoanStage(loan.getId(), loan.getStatus());

        try {
            if(loan.getPartner().name().equals(PartnerEnum.CASHFREE.name()))
                subscriptionDetailsService.cancelCashFreeSubscription(loan.getSubscriptionId());
            if(loan.getPartner().name().equals(PartnerEnum.DECENTRO.name()))
                subscriptionDetailsService.cancelDecentroSubscription(loan.getDecentroMandateId(), loan.getId());
        } catch (ApplicationException ex) {
            log.error("Error occurred during cancellation of subscription ", ex);
        }

        // SMS integration for mandate settled by cash
        try {
            User lender = userService.findById(loan.getLenderId());
            User borrower = userService.findById(loan.getBorrowerId());
            
            if (lender != null && borrower != null) {
                String borrowerOwnerBusinessName = loan.getBorrowerBusinessName();
                
                String supplierOwnerBusinessName;
                if (lender.getOwnerId() != null) {
                    try {
                        User lenderOwner = userService.findById(lender.getOwnerId());
                        if (lenderOwner != null && StringUtils.isNotEmpty(lenderOwner.getBusinessName())) {
                            supplierOwnerBusinessName = lenderOwner.getBusinessName();
                        } else {
                            supplierOwnerBusinessName = lender.getBusinessName();
                        }
                    } catch (Exception ex) {
                        log.warn("Error fetching lender owner for lender ID: {}", lender.getId(), ex);
                        supplierOwnerBusinessName = lender.getBusinessName();
                    }
                } else {
                    supplierOwnerBusinessName = lender.getBusinessName();
                }
                
                // Send SMS to supplier (lender)
                if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                    boolean supplierSmsResult = smsService.mandateSettledByCashSupplierSms(
                        lender.getPhoneNumber(),
                        loan.getLoanAmount(),
                        borrowerOwnerBusinessName,
                        null // URL will default to circlepay.in
                    );
                    
                    if (supplierSmsResult) {
                        log.info("Successfully sent mandate settled by cash SMS to supplier (lender) ID: {} at phone: {}", 
                                lender.getId(), lender.getPhoneNumber());
                    } else {
                        log.warn("Failed to send mandate settled by cash SMS to supplier (lender) ID: {} at phone: {}", 
                                lender.getId(), lender.getPhoneNumber());
                    }
                    
                    // Send Firebase notification to lender (settlement SMS should go to lenderOwnerId if exists, else lenderId)
                    try {
                        Long targetUserId = lender.getOwnerId() != null ? lender.getOwnerId() : lender.getId();
                        Map<String, String> params = new HashMap<>();
                        params.put("transactionId", loan.getId().toString());
                        
                        firebaseNotificationService.sendFcm(
                            targetUserId,
                            "Payment cancelled",
                            "You cancelled future payment of ₹" + loan.getLoanAmount() + " with " + loan.getBorrowerBusinessName() + ".",
                            "TransactionLog",
                            params
                        );
                        log.info("Firebase notification sent to lender {}", targetUserId);
                    } catch (Exception fcmEx) {
                        log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                    }
                } else {
                    log.warn("No phone number found for lender ID: {}, skipping supplier SMS notification", lender.getId());
                }
                
                // Send SMS to merchant (borrower)
                if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                    boolean merchantSmsResult = smsService.mandateSettledByCashMerchantSms(
                        borrower.getPhoneNumber(),
                        supplierOwnerBusinessName,
                        loan.getLoanAmount(),
                        null // URL will default to circlepay.in
                    );
                    
                    if (merchantSmsResult) {
                        log.info("Successfully sent mandate settled by cash SMS to merchant (borrower) ID: {} at phone: {}", 
                                borrower.getId(), borrower.getPhoneNumber());
                    } else {
                        log.warn("Failed to send mandate settled by cash SMS to merchant (borrower) ID: {} at phone: {}", 
                                borrower.getId(), borrower.getPhoneNumber());
                    }
                    
                    // Send Firebase notification to borrower
                    try {
                        Map<String, String> params = new HashMap<>();
                        params.put("transactionId", loan.getId().toString());
                        
                        firebaseNotificationService.sendFcm(
                                borrower.getId(),
                                "Payment cancelled",
                                supplierOwnerBusinessName + " cancelled your future payment of ₹" + loan.getLoanAmount() + ".",
                                "TransactionLog",
                                params
                        );
                        log.info("Firebase notification sent to borrower {}", borrower.getId());
                    } catch (Exception fcmEx) {
                        log.error("Error sending Firebase notification to borrower: {}", fcmEx.getMessage(), fcmEx);
                    }
                } else {
                    log.warn("No phone number found for borrower ID: {}, skipping merchant SMS notification", borrower.getId());
                }
            } else {
                log.warn("Could not fetch lender or borrower for loan ID: {}, skipping SMS notifications", loan.getId());
            }
        } catch (Exception smsEx) {
            log.error("Error sending mandate settled by cash SMS notifications for loan ID: {}: {}", 
                    loan.getId(), smsEx.getMessage(), smsEx);
        }

        return loan;
    }


    public ByteArrayInputStream downloadPaidPayments(Map<String, Object> params) throws ApplicationException {


        try (Workbook workbook = new XSSFWorkbook();) {
            Sheet sheet = workbook.createSheet("Payment");

            Row headerRow = sheet.createRow(0);

            headerRow.createCell(0).setCellValue("Debit Account Number  \n" +
                    "(Mandatory)");
            headerRow.createCell(1).setCellValue("Transaction Amount  \n" +
                    "(Mandatory)");
            headerRow.createCell(2).setCellValue("Transaction Currency \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(3).setCellValue("Beneficiary Name  \n" +
                    "(Mandatory)");

            headerRow.createCell(4).setCellValue("Beneficiary Account Number  \n" +
                    "(Mandatory)");
            headerRow.createCell(5).setCellValue("Beneficiary IFSC Code  \n" +
                    "(Mandatory)");
            headerRow.createCell(6).setCellValue("Transaction Date  \n" +
                    "(Mandatory)");
            headerRow.createCell(7).setCellValue("Payment Mode  \n" +
                    "(Mandatory)");

            headerRow.createCell(8).setCellValue("Customer Reference Number  \n" +
                    "(Mandatory)");
            headerRow.createCell(9).setCellValue("Beneficiary Nickname/Code  \n" +
                    "(Mandatory)");
            headerRow.createCell(10).setCellValue("Bank Account Type \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(11).setCellValue("Beneficiary Type \n" +
                    "(Non-Mandatory)");

            headerRow.createCell(12).setCellValue("LEI \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(13).setCellValue("Debit Narration \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(14).setCellValue("Credit Narration \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(15).setCellValue("Invoice Number \n" +
                    "(Non-Mandatory)");

            headerRow.createCell(16).setCellValue("Beneficiary Address 1 \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(17).setCellValue("Beneficiary Address 2 \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(18).setCellValue("Beneficiary Address 3 \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(19).setCellValue("Beneficiary City \n" +
                    "(Non-Mandatory)");

            headerRow.createCell(20).setCellValue("Beneficiary State \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(21).setCellValue("Beneficiary Pin Code \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(22).setCellValue("Beneficiary Email address 1 \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(23).setCellValue("Beneficiary Email address 2 \n" +
                    "(Non-Mandatory)");

            headerRow.createCell(24).setCellValue("Beneficiary Mobile Number \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(25).setCellValue("Add Info1 \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(26).setCellValue("Add Info2 \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(27).setCellValue("Add Info3 \n" +
                    "(Non-Mandatory)");

            headerRow.createCell(28).setCellValue("Add Info4 \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(29).setCellValue("Add Info5 \n" +
                    "(Non-Mandatory)");
            headerRow.createCell(30).setCellValue("Add Info6 \n" +
                    "(Non-Mandatory)");


            int pageNo = 0;
            int pageSize = 100;
            int rowNum = 1;


            Page<RepaymentSchedule> repaymentSchedulePage = Page.empty();

            repaymentSchedulePage = repaymentScheduleService.findRepaymentSchedulesByDynamicFilter(
                    params,
                    PageRequest.of(pageNo, pageSize , Sort.by("createdAt").descending()));

            log.info("------ > SIZE : {} ", repaymentSchedulePage.getContent().size() );

            while (!CollectionUtils.isEmpty(repaymentSchedulePage.getContent())) {

                for(RepaymentSchedule repaymentSchedule : repaymentSchedulePage.getContent()) {

                    log.info("Processing repayment ID: {}, remarks: {}, amountPaid: {}", 
                            repaymentSchedule.getId(), repaymentSchedule.getRemarks(), 
                            repaymentSchedule.getRepaymentAmountPaid());

                    if(StringUtils.isNotEmpty(repaymentSchedule.getRemarks())
                            && repaymentSchedule.getRemarks().equals("PAID_BY_CASH")) {
                        log.info("Skipping repayment ID {} due to PAID_BY_CASH remark", repaymentSchedule.getId());
                        continue;
                    }

                    if(repaymentSchedule.getRepaymentAmountPaid() != null && 
                       repaymentSchedule.getRepaymentAmountPaid().compareTo(BigDecimal.ONE) == 0) {
                        log.info("Skipping repayment ID {} due to token payment (amount: {})", 
                                repaymentSchedule.getId(), repaymentSchedule.getRepaymentAmountPaid());
                        continue;
                    }

                    Loans loan = loanService.getLoansById(repaymentSchedule.getLoanId()).get();
                    
                    if(loan.getIsApproved() != null && !loan.getIsApproved()) {
                        log.info("Skipping repayment ID {} due to loan not approved (isApproved: {})", 
                                repaymentSchedule.getId(), false);
                        continue;
                    }
                    User lender = userService.findById(loan.getLenderId());
                    User borrower = userService.findById(loan.getBorrowerId());

                    List<Long> testUsers = List.of(4L, 29L, 117L, 62L, 79L, 80L, 169L, 181L);

                    if(testUsers.contains(lender.getId()) || testUsers.contains(borrower.getId())) {
                        log.info("Skipping repayment ID {} due to test lender ID: {}",
                                repaymentSchedule.getId(), lender.getId());
                        continue;
                    }

                    log.info("Adding repayment ID {} to Excel report", repaymentSchedule.getId());

                    Row dataRow = sheet.createRow(rowNum++);

                    LocalDate today = LocalDate.now();
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                    String paymentDate = today.format(formatter);

                    User owner = null;
                    if(lender.getOwnerId() != null)
                        owner = userService.findById(lender.getOwnerId());


                    dataRow.createCell(0).setCellValue(trimValue("000000000000000"));
                    dataRow.createCell(1).setCellValue(repaymentSchedule.getRepaymentAmountExpected().intValue());
                    dataRow.createCell(2).setCellValue("");
                    dataRow.createCell(3).setCellValue(trimValue(owner != null ? owner.getBeneficiaryAccountName() : lender.getBeneficiaryAccountName()));
                    dataRow.createCell(4).setCellValue(trimValue(owner != null ? owner.getBeneficiaryAccountNumber() : lender.getBeneficiaryAccountNumber()));

                    dataRow.createCell(5).setCellValue(trimValue(owner != null ? owner.getBeneficiaryIfscCode() : lender.getBeneficiaryIfscCode()));
                    dataRow.createCell(6).setCellValue(trimValue(paymentDate));
                    dataRow.createCell(7).setCellValue(trimValue("IMPS"));
                    dataRow.createCell(8).setCellValue(trimValue("USER-"+repaymentSchedule.getId()));   // unique reference number from repaymentSchedule



                    dataRow.createCell(9).setCellValue(trimValue(owner != null ? (owner.getFirstName() != null ? trimValue(owner.getFirstName())+"Per" : "Per") : (lender.getFirstName() != null ? trimValue(lender.getFirstName())+"Per" : "Per")));

                    dataRow.createCell(10).setCellValue("");
                    dataRow.createCell(11).setCellValue("");
                    dataRow.createCell(12).setCellValue("");

                    String value = "";
                    if(StringUtils.isNotEmpty(loan.getBorrowerBusinessName()))
                        value = loan.getBorrowerBusinessName();
                    else if(StringUtils.isNotEmpty(loan.getBorrowerName()))
                        value = loan.getBorrowerName();
                    else if(StringUtils.isNotEmpty(loan.getBorrowerPhoneNumber()))
                        value = loan.getBorrowerPhoneNumber();
                    else
                        value = "CPID-"+repaymentSchedule.getId().toString();

                    dataRow.createCell(13).setCellValue(trimValue(value).length() > 25 ? trimValue(value).substring(0, 25) : trimValue(value));
                    dataRow.createCell(14).setCellValue(trimValue(value).length() > 25 ? trimValue(value).substring(0, 25) : trimValue(value));

                    dataRow.createCell(15).setCellValue("");
                    dataRow.createCell(16).setCellValue("");
                    dataRow.createCell(17).setCellValue("");
                    dataRow.createCell(18).setCellValue("");
                    dataRow.createCell(19).setCellValue("");

                    dataRow.createCell(20).setCellValue("");
                    dataRow.createCell(21).setCellValue("");
                    dataRow.createCell(22).setCellValue("");
                    dataRow.createCell(23).setCellValue("");
                    dataRow.createCell(24).setCellValue("");

                    dataRow.createCell(25).setCellValue("");
                    dataRow.createCell(26).setCellValue("");
                    dataRow.createCell(27).setCellValue("");
                    dataRow.createCell(28).setCellValue("");
                    dataRow.createCell(29).setCellValue("");

                    dataRow.createCell(29).setCellValue("");


                }

                if(pageNo == 5)
                    break;

                pageNo++;

                repaymentSchedulePage = repaymentScheduleService.findRepaymentSchedulesByDynamicFilter(
                        params,
                        PageRequest.of(pageNo, pageSize , Sort.by("createdAt").descending()));
            }

            // Additional logic: Process loan approvals from today
            LocalDate today = LocalDate.now();
            log.info("Fetching loan approvals for date: {}", today);
            
            List<LoanApproval> approvedLoans = loanApprovalRepository.findByIsApprovedAndLastApprovalDate(true, today);
            log.info("Found {} approved loans for yesterday", approvedLoans.size());
            
            if (!approvedLoans.isEmpty()) {
                for (LoanApproval loanApproval : approvedLoans) {
                    log.info("Processing approved loan ID: {}", loanApproval.getLoanId());
                    
                    // Fetch all payment schedules for this loan
                    List<RepaymentSchedule> paymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loanApproval.getLoanId());
                    
                    for (RepaymentSchedule schedule : paymentSchedules) {
                        // Check if status is PAID and updatedDateExpected is equal or before yesterday
                        if ("PAID".equals(schedule.getStatus()) && 
                            schedule.getUpdatedDateExpected() != null &&
                            !schedule.getUpdatedDateExpected().isAfter(today.minusDays(1L))) {
                            
                            // Check remarks condition (null or not PAID_BY_CASH)
                            if (schedule.getRemarks() == null || 
                                !"PAID_BY_CASH".equals(schedule.getRemarks())) {
                                
                                log.info("Adding approved loan repayment ID {} to Excel report", schedule.getId());
                                
                                Loans loan = loanService.getLoansById(schedule.getLoanId()).get();
                                User lender = userService.findById(loan.getLenderId());
                                
                                Row dataRow = sheet.createRow(rowNum++);
                                
                                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                                String paymentDate = today.format(formatter);
                                
                                User owner = null;
                                if(lender.getOwnerId() != null)
                                    owner = userService.findById(lender.getOwnerId());
                                
                                dataRow.createCell(0).setCellValue(trimValue("000000000000000"));
                                dataRow.createCell(1).setCellValue(schedule.getRepaymentAmountExpected().intValue());
                                dataRow.createCell(2).setCellValue("");
                                dataRow.createCell(3).setCellValue(trimValue(owner != null ? owner.getBeneficiaryAccountName() : lender.getBeneficiaryAccountName()));
                                dataRow.createCell(4).setCellValue(trimValue(owner != null ? owner.getBeneficiaryAccountNumber() : lender.getBeneficiaryAccountNumber()));
                                
                                dataRow.createCell(5).setCellValue(trimValue(owner != null ? owner.getBeneficiaryIfscCode() : lender.getBeneficiaryIfscCode()));
                                dataRow.createCell(6).setCellValue(trimValue(paymentDate));
                                dataRow.createCell(7).setCellValue(trimValue("IMPS"));
                                dataRow.createCell(8).setCellValue(trimValue("USER-"+schedule.getId()));
                                
                                dataRow.createCell(9).setCellValue(trimValue(owner != null ? (owner.getFirstName() != null ? trimValue(owner.getFirstName())+"Per" : "Per") : (lender.getFirstName() != null ? trimValue(lender.getFirstName())+"Per" : "Per")));
                                
                                dataRow.createCell(10).setCellValue("");
                                dataRow.createCell(11).setCellValue("");
                                dataRow.createCell(12).setCellValue("");
                                
                                String value = "";
                                if(StringUtils.isNotEmpty(loan.getBorrowerBusinessName()))
                                    value = loan.getBorrowerBusinessName();
                                else if(StringUtils.isNotEmpty(loan.getBorrowerName()))
                                    value = loan.getBorrowerName();
                                else if(StringUtils.isNotEmpty(loan.getBorrowerPhoneNumber()))
                                    value = loan.getBorrowerPhoneNumber();
                                else
                                    value = "CPID-"+schedule.getId().toString();
                                
                                dataRow.createCell(13).setCellValue(trimValue(value));
                                dataRow.createCell(14).setCellValue(trimValue(value));
                                
                                // Set remaining cells to empty values
                                for (int i = 15; i <= 30; i++) {
                                    dataRow.createCell(i).setCellValue("");
                                }
                            } else {
                                log.info("Skipping repayment ID {} due to PAID_BY_CASH remark", schedule.getId());
                            }
                        } else {
                            log.info("Skipping repayment ID {} - status: {}, updatedDate: {}", 
                                    schedule.getId(), schedule.getStatus(), schedule.getUpdatedDateExpected());
                        }
                    }
                }
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            log.info("downloadingReport ..... wring to workbook");
            workbook.write(outputStream);
            return new ByteArrayInputStream(outputStream.toByteArray());
        } catch (Exception e) {
            log.error("Error : ", e);
            throw new ApplicationException("Error in downloading report : ");
        }
    }

    public Boolean readBankExcelFile(MultipartFile file) throws IOException {

        int counter = 0;
        boolean startOperation = false;
        log.info("file info : {} ", file.getSize());
        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0); // Read first sheet
            Iterator<Row> rowIterator = sheet.iterator();
            rowIterator.next();

            while (rowIterator.hasNext()) {

                counter++;

                Row row = rowIterator.next();

                if(startOperation) {


                    String amount = getCellValueAsString(row.getCell(5));
                    String settlementAccountNo = getCellValueAsString(row.getCell(7));
                    String settlementAccountIfsc = getCellValueAsString(row.getCell(9));
                    String settlementAccountBranch = getCellValueAsString(row.getCell(10));


                    String settlementReference = getCellValueAsString(row.getCell(14));

                    if(StringUtils.isEmpty(settlementReference))
                        break;

                    String settlementDate = getCellValueAsString(row.getCell(17));

                    Long paymentScheduleId = Long.parseLong(getCellValueAsString(row.getCell(23)).split("-")[1]);



                    log.info("Processing row {}: Settlement Reference: {}, Settlement Date: {}, Payment Schedule ID: {}", 
                            counter, 
                            getCellValueAsString(row.getCell(14)), 
                            getCellValueAsString(row.getCell(17)),
                            Long.parseLong(getCellValueAsString(row.getCell(23)).split("-")[1]));
                    



                    Optional<RepaymentSchedule> optionalRepaymentSchedule = repaymentScheduleService.findById(paymentScheduleId);

                    if(optionalRepaymentSchedule.isPresent()) {
                        RepaymentSchedule repaymentSchedule = optionalRepaymentSchedule.get();
                        Loans loan = loanService.getLoansById(repaymentSchedule.getLoanId()).get();
                        User lender = userService.findById(loan.getLenderId());
                        User borrower = userService.findById(loan.getBorrowerId());

                        User lenderOwner = null;
                        if(lender.getOwnerId() != null)
                            lenderOwner = userService.findById(lender.getOwnerId());

                        // If Repayment is already settled i.e. file was already uploaded then do not process duplicate upload
                        if(StringUtils.isEmpty(repaymentSchedule.getSettlementReference())) {
                            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                            LocalDate settlementDateObj = LocalDate.parse(settlementDate, formatter);

                            repaymentSchedule.setSettlementDate(settlementDateObj);
                            repaymentSchedule.setSettlementStatus("SETTLED");
                            repaymentSchedule.setStatus(RepaymentStatus.SETTLED.name());
                            repaymentSchedule.setSettlementReference(settlementReference);


                            Settlement settlement = Settlement.builder()
                                    .bankUtrNo(settlementReference)
                                    .settlementDate(settlementDateObj)
                                    .settlementAmount(new BigDecimal(amount.replace("INR ", "").replace(",", "")))
                                    .settlementAccountNo(settlementAccountNo)
                                    .settlementAccountIfsc(settlementAccountIfsc)
                                    .settlementAccountBranch(settlementAccountBranch)
                                    .customerName(((StringUtils.isNotEmpty(borrower.getFirstName()) ? borrower.getFirstName() : "") +
                                                 (StringUtils.isNotEmpty(borrower.getLastName()) ? " " + borrower.getLastName() : "")).trim())
                                    .customerBusinessName(StringUtils.isNotEmpty(loan.getBorrowerBusinessName()) ?
                                                         loan.getBorrowerBusinessName() : borrower.getBusinessName())
                                    .customerPhone(borrower.getPhoneNumber())
                                    .collectionBy(((StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "") +
                                            (StringUtils.isNotEmpty(lender.getLastName()) ? " " + lender.getLastName() : "")).trim())
                                    .circlePayTransactionId("CPID-"+repaymentSchedule.getId())
                                    .circlePayTransactionDate(repaymentSchedule.getUpdatedDateExpected())
                                    .autopaySetupDate(loan.getCreatedAt().toInstant().atZone(ZoneId.systemDefault()).toLocalDate())
                                    .remarks(loan.getLenderRemarks())
                                    .partyCode(loan.getPartyCode())
                                    .repaymentScheduleId(repaymentSchedule.getId())
                                    .loanId(loan.getId())
                                    .lenderId(lenderOwner != null ? lenderOwner.getId() : lender.getId())
                                    .borrowerId(borrower.getId())
                                    .emailSent(Boolean.FALSE)
                                    .build();

                            settlementRepository.save(settlement);


                            repaymentScheduleService.saveRepaymentScheduleObj(repaymentSchedule);

                            boolean isLoanSettled = true;

                            List<RepaymentSchedule> repaymentSchedules = repaymentScheduleService.getRepaymentsByLoanId(loan.getId());

                            for(RepaymentSchedule obj : repaymentSchedules) {

                                if(obj.getIsTokenPayment() != null && obj.getIsTokenPayment().equals(Boolean.TRUE))
                                    continue;

                                if(!obj.getStatus().equals(LoanStatus.SETTLED.name())) {
                                    isLoanSettled = false;
                                    break;
                                }
                            }

                            // all repayments should be settled and loan should not be of type subscription/prepaid
                            if (isLoanSettled && loan.getIsPostPaid().equals(Boolean.TRUE)) {
                                loan.setStatus(LoanStatus.SETTLED.name());
                                loan.setFinalPaymentDate(settlementDateObj);
                                loan = loanService.saveLoansObj(loan);
                                loansStagesService.createLoanStage(loan.getId(), loan.getStatus());
                            }

                        }

                    }

                }

                if(!startOperation && getCellValueAsString(row.getCell(14)).equals("UTR"))
                    startOperation = true;

            }

            log.info("counter : {} ", counter);
        } catch (Exception ex) {
            log.error("Error in processing bank response : ", ex);
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    double numValue = cell.getNumericCellValue();
                    if (numValue == (long) numValue) { // Check if it's a whole number
                        return String.valueOf((long) numValue);
                    } else {
                        return String.valueOf(numValue);
                    }
                }
            case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
            case FORMULA: return cell.getCellFormula();
            default: return "";
        }
    }

    public Page<UserDto> getRecentCollectUsers(Long userId, Pageable pageable) {
        return loanService.getRecentCollectUsers(userId, pageable);
    }

    public Page<UserDto> getRecentTransactionUsers(Long userId, Pageable pageable, Map<String, String> params) {
        return loanService.getRecentTransactionUsers(userId, pageable, params);
    }

    private String trimValue(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }

    public String getMessageString(ACTION action, Long loanId) throws ApplicationException {
        log.info("TransactionService getMessageString with action: {} and loanId: {}", action, loanId);
        
        Optional<Loans> optionalLoan = loanService.getLoansById(loanId);
        if(optionalLoan.isEmpty()) {
            throw new ApplicationException("Loan not found", HttpStatus.BAD_REQUEST);
        }
        
        Loans loan = optionalLoan.get();
        
        if(StringUtils.isEmpty(loan.getDecentroReferenceId())) {
            throw new ApplicationException("Decentro reference ID is not available for this loan", HttpStatus.BAD_REQUEST);
        }
        
        User lender = userService.findById(loan.getLenderId());
        User lenderOwner = null;
        
        if(lender.getOwnerId() != null) {
            lenderOwner = userService.findById(lender.getOwnerId());
        }
        
        String ownerName;
        if(lenderOwner != null) {
            if(StringUtils.isEmpty(lenderOwner.getFirstName()) && StringUtils.isEmpty(lenderOwner.getLastName())) {
                throw new ApplicationException("Lender owner name is not available", HttpStatus.BAD_REQUEST);
            }
            ownerName = lenderOwner.getFirstName();
            if(!StringUtils.isEmpty(lenderOwner.getLastName())) {
                ownerName = ownerName + " " + lenderOwner.getLastName();
            }
        } else {
            if(StringUtils.isEmpty(lender.getFirstName()) && StringUtils.isEmpty(lender.getLastName())) {
                throw new ApplicationException("Lender name is not available", HttpStatus.BAD_REQUEST);
            }
            ownerName = lender.getFirstName();
            if(!StringUtils.isEmpty(lender.getLastName())) {
                ownerName = ownerName + " " + lender.getLastName();
            }
        }
        
        if(loan.getPartner() != null && loan.getPartner().name().equals(PartnerEnum.DECENTRO.name())) {
            Optional<DecentroTracker> optionalDecentroTracker = decentroTrackerRepository.findByReferenceIdAndDecentroAction(
                    loan.getDecentroReferenceId(), "MANDATE_CREATE_RESPONSE");
            
            if(optionalDecentroTracker.isEmpty()) {
                throw new ApplicationException("Decentro tracker not found for reference ID: " + loan.getDecentroReferenceId(), HttpStatus.BAD_REQUEST);
            }
            
            DecentroTracker decentroTracker = optionalDecentroTracker.get();
            
            if(StringUtils.isEmpty(decentroTracker.getData())) {
                throw new ApplicationException("Decentro tracker data is empty", HttpStatus.BAD_REQUEST);
            }
            
            try {
                ObjectMapper objectMapper = new ObjectMapper();
                DecentroMandateResponse decentroMandateResponse = objectMapper.readValue(decentroTracker.getData(), DecentroMandateResponse.class);
                
                if(decentroMandateResponse.getData() == null || 
                   decentroMandateResponse.getData().getMandateDetail() == null || 
                   decentroMandateResponse.getData().getMandateDetail().getMandateLinks() == null ||
                   decentroMandateResponse.getData().getMandateDetail().getMandateLinks().isEmpty()) {
                    throw new ApplicationException("Mandate links not available in decentro response", HttpStatus.BAD_REQUEST);
                }
                
                String mandateUrl = decentroMandateResponse.getData().getMandateDetail().getMandateLinks().get("common_uri");
                
                if(StringUtils.isEmpty(mandateUrl)) {
                    throw new ApplicationException("Common URI not found in mandate links", HttpStatus.BAD_REQUEST);
                }
                
                String messageString = String.format("%s has requested to create a mandate of amount ₹ %s Please click on %s to continue..", 
                        ownerName, loan.getLoanAmount(), mandateUrl);
                
                log.info("Generated message string: {}", messageString);
                return messageString;
                
            } catch (JsonProcessingException e) {
                log.error("Error parsing decentro tracker data", e);
                throw new ApplicationException("Error parsing decentro tracker data: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } else {
            throw new ApplicationException("Cashfree logic is not implemented yet", HttpStatus.NOT_IMPLEMENTED);
        }
    }
}
