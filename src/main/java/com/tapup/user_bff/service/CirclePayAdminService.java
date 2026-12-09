package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.app_enum.RepaymentStatus;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewLinkAuthResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewQRAuthResponse;
import com.tapup.user_bff.dto.request.UpdateScheduleRequest;
import com.tapup.user_bff.dto.response.TransactionDetailResponse;
import com.tapup.user_bff.dto.transaction.RepaymentDto;
import com.tapup.user_bff.dto.transaction.TransactionDto;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.repository.LoansRepository;
import com.tapup.user_bff.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class CirclePayAdminService {

    private final UserRepository userRepository;
    private final LoansRepository loansRepository;
    private final LoanService loanService;
    private final UserService userService;
    private final RepaymentScheduleService repaymentScheduleService;

    @Autowired
    public CirclePayAdminService(UserRepository userRepository,
                                LoansRepository loansRepository,
                                LoanService loanService,
                                UserService userService,
                                RepaymentScheduleService repaymentScheduleService) {
        this.userRepository = userRepository;
        this.loansRepository = loansRepository;
        this.loanService = loanService;
        this.userService = userService;
        this.repaymentScheduleService = repaymentScheduleService;
    }

    /**
     * Get all users who are owners (is_owner = true)
     * @return List of owner users
     */
    public List<User> getAllOwnerUsers() {
        log.info("Fetching all users where is_owner = true");
        List<User> ownerUsers = userRepository.findByIsOwnerTrue();
        log.info("Found {} owner users", ownerUsers.size());
        return ownerUsers;
    }

    /**
     * Update party code for a loan
     * @param loanId The ID of the loan to update
     * @param partyCode The new party code to set
     * @return Updated loan object
     * @throws ApplicationException if loan is not found
     */
    public Loans updateLoanPartyCode(Long loanId, String partyCode) throws ApplicationException {
        log.info("Attempting to update party code for loan ID: {} to: {}", loanId, partyCode);

        // Fetch the loan
        Optional<Loans> loanOptional = loansRepository.findById(loanId);
        if (!loanOptional.isPresent()) {
            log.error("Loan not found with ID: {}", loanId);
            throw new ApplicationException("Loan not found with ID: " + loanId, HttpStatus.NOT_FOUND);
        }

        Loans loan = loanOptional.get();
        String oldPartyCode = loan.getPartyCode();

        log.info("Found loan ID: {} with current party code: {}", loanId, oldPartyCode);

        // Update party code
        loan.setPartyCode(partyCode);
        Loans updatedLoan = loansRepository.save(loan);

        log.info("Successfully updated loan ID: {} party code from '{}' to '{}'",
                loanId, oldPartyCode, partyCode);

        return updatedLoan;
    }


    public TransactionDetailResponse getTransactionDetailsByKey(String key) throws ApplicationException, JsonProcessingException {
        log.info("CirclePayAdminService - getTransactionDetailsByKey - key: {}", key);
        Optional<Loans> optionalLoans = loanService.getLoanByKey(key);
        if(optionalLoans.isEmpty()) {
            log.error("CirclePayAdminService - getTransactionDetailsByKey - Transaction not found for key: {}", key);
            throw new ApplicationException("Transaction not found", HttpStatus.BAD_REQUEST);
        }

        log.info("CirclePayAdminService - getTransactionDetailsByKey - Found loan ID: {} for key: {}", optionalLoans.get().getId(), key);
        return getTransactionDetail(optionalLoans.get().getId());
    }

    public TransactionDetailResponse getTransactionDetail(Long loanId) throws ApplicationException, JsonProcessingException {
        log.info("CirclePayAdminService - getTransactionDetail - Fetching transaction details for loan ID: {}", loanId);

        ObjectMapper objectMapper = new ObjectMapper();
        Optional<Loans> optionalLoans = loanService.getLoansById(loanId);


        if(optionalLoans.isEmpty()) {
            log.error("CirclePayAdminService - getTransactionDetail - Transaction not found for loan ID: {}", loanId);
            throw new ApplicationException("Transaction not found", HttpStatus.BAD_REQUEST);
        }

        Loans loan = optionalLoans.get();
        log.info("CirclePayAdminService - getTransactionDetail - Found loan ID: {}, Lender ID: {}, Borrower ID: {}, Status: {}",
                loan.getId(), loan.getLenderId(), loan.getBorrowerId(), loan.getStatus());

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
                .latitude(loan.getLatitude())
                .longitude(loan.getLongitude())
                .reviewedAt(loan.getReviewedAt())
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

    /**
     * Update repayment schedule date and/or amount
     * Admin version that delegates to RepaymentScheduleService
     *
     * @param request UpdateScheduleRequest containing repaymentScheduleId, scheduleOn date, and optional updatedAmount
     * @param actorId The admin user ID performing the update
     * @return Updated RepaymentSchedule object
     * @throws ApplicationException if validation fails or schedule not found
     */
    public RepaymentSchedule updateSchedule(UpdateScheduleRequest request, Long actorId) throws ApplicationException {
        log.info("CirclePayAdminService - updateSchedule - Schedule ID: {}, New Date: {}, New Amount: {}, Actor ID: {}",
                request.getRepaymentScheduleId(), request.getScheduleOn(), request.getUpdatedAmount(), actorId);

        // Delegate to RepaymentScheduleService which handles all business logic and validations
        RepaymentSchedule updatedSchedule = repaymentScheduleService.updateSchedule(request, actorId);

        log.info("CirclePayAdminService - updateSchedule - Successfully updated schedule ID: {} by actor: {}",
                request.getRepaymentScheduleId(), actorId);

        return updatedSchedule;
    }

    public Loans updateLoanRemarks(Long loanId, String remarks, Long loggedInUserId) throws ApplicationException {
        log.info("AdminService updateLoanRemarks started with loanId: {}, remarks: {}, loggedInUserId: {}",
                loanId, remarks, loggedInUserId);

        // Fetch loan object
        Optional<Loans> optionalLoan = loanService.getLoansById(loanId);
        if (optionalLoan.isEmpty()) {
            throw new ApplicationException("Loan not found with ID: " + loanId, HttpStatus.NOT_FOUND);
        }

        Loans loan = optionalLoan.get();

        // ADMIN and MANAGER can update remarks for any loan without authorization checks
        // as they have administrative privileges

        // Update loan remarks
        loan.setLenderRemarks(remarks);
        Loans updatedLoan = loanService.saveLoansObj(loan);

        log.info("Successfully updated remarks for loan ID: {} by admin user: {}", loanId, loggedInUserId);
        return updatedLoan;
    }

    /**
     * Mark a loan as reviewed by setting reviewedAt timestamp
     * @param loanId The loan ID to mark as reviewed
     * @return true if successfully marked as reviewed
     * @throws ApplicationException if loan is not found
     */
    public boolean markLoanAsReviewed(Long loanId, boolean markReviewed) throws ApplicationException {
        log.info("CirclePayAdminService - markLoanAsReviewed - Marking loan ID: {} as reviewed", loanId);

        // Fetch loan
        Optional<Loans> loanOptional = loansRepository.findById(loanId);

        if (loanOptional.isEmpty()) {
            log.error("CirclePayAdminService - markLoanAsReviewed - Loan not found with ID: {}", loanId);
            throw new ApplicationException("Loan not found with ID: " + loanId, HttpStatus.BAD_REQUEST);
        }

        Loans loan = loanOptional.get();

        // Set reviewedAt to current timestamp
        if(markReviewed)
            loan.setReviewedAt(new Date());
        else
            loan.setReviewedAt(null);

        // Save loan
        loansRepository.save(loan);

        log.info("CirclePayAdminService - markLoanAsReviewed - Successfully marked loan ID: {} as reviewed at: {}",
                loanId, loan.getReviewedAt());

        return true;
    }

}