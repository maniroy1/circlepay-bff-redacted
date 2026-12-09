package com.tapup.user_bff.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.request.UpdateRemarksRequest;
import com.tapup.user_bff.dto.request.UpdateScheduleRequest;
import com.tapup.user_bff.dto.response.GetTransactionsResponse;
import com.tapup.user_bff.dto.response.TransactionDetailResponse;
import com.tapup.user_bff.dto.transaction.TransactionDto;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.UserTracker;
import com.tapup.user_bff.repository.UserTrackerRepository;
import com.tapup.user_bff.service.CirclePayAdminService;
import com.tapup.user_bff.service.TransactionService;
import com.tapup.user_bff.utils.EmailService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.tapup.user_bff.constants.ApplicationConstant.INTERNAL_ERROR_MESSAGE;

@Hidden
@RestController
@Slf4j
@RequestMapping("/circlepayfolks/")
public class CirclePayAdminController {

    private final CirclePayAdminService circlePayAdminService;
    private final EmailService emailService;
    private final TransactionService transactionService;
    private final UserTrackerRepository userTrackerRepository;

    @Autowired
    public CirclePayAdminController(CirclePayAdminService circlePayAdminService,
                                   EmailService emailService,
                                   TransactionService transactionService,
                                   UserTrackerRepository userTrackerRepository) {
        this.circlePayAdminService = circlePayAdminService;
        this.emailService = emailService;
        this.transactionService = transactionService;
        this.userTrackerRepository = userTrackerRepository;
    }

    /**
     * Get all users who are owners (is_owner = true)
     * @return List of owner users
     */
    @GetMapping("/getOwnerUsers")
    public ResponseEntity getOwnerUsers() {
        try {
            log.info("CirclePayAdminController - getOwnerUsers API called");
            List<User> ownerUsers = circlePayAdminService.getAllOwnerUsers();
            return ResponseEntity.ok(BaseResponse.builder().data(ownerUsers).build());
        } catch (Exception e) {
            log.error("Error in getOwnerUsers: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "CirclePay Admin - Get Owner Users Error",
                e,
                "production-server-1",
                "Production",
                "CirclePayAdminController - getOwnerUsers"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().build());
        }
    }


    @GetMapping("/transactions")
    public ResponseEntity getTransactions(@RequestParam(required = true) Map<String, String> queryParams) {
        try {
            Long id = Long.valueOf(queryParams.get("id"));
            log.info("TransactionController getTransactions user Id : {}, queryParams : {}", id, queryParams);
            GetTransactionsResponse response =  transactionService.getTransactionsResponse(id, queryParams);

            // Populate borrower tracker data for each transaction
            for(TransactionDto dto : response.getTransactionDtos()) {
                if (dto.getBorrowerId() != null) {
                    try {
                        List<UserTracker> borrowerTrackers = userTrackerRepository.findTop10ByUserIdOrderByCreatedAtDesc(dto.getBorrowerId());
                        dto.setBorrowerTrackerData(borrowerTrackers);
                        log.info("Fetched {} user trackers for borrower ID: {}", borrowerTrackers.size(), dto.getBorrowerId());
                    } catch (Exception e) {
                        log.error("Error fetching user trackers for borrower ID: {} - {}", dto.getBorrowerId(), e.getMessage());
                        // Continue processing other transactions even if one fails
                    }
                }
            }

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Get Transactions",
                    e,
                    "production-server-1",
                    "Production",
                    "TransactionController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    /**
     * Update party code for a loan
     * @param loanId The ID of the loan to update
     * @param partyCode The new party code to set
     * @return Updated loan object
     */
    @PutMapping("/updateLoanPartyCode")
    public ResponseEntity updateLoanPartyCode(
            @RequestParam Long loanId,
            @RequestParam String partyCode) {
        try {
            log.info("CirclePayAdminController - updateLoanPartyCode API called with loanId: {}, partyCode: {}",
                    loanId, partyCode);

            Loans updatedLoan = circlePayAdminService.updateLoanPartyCode(loanId, partyCode);

            log.info("CirclePayAdminController - Successfully updated party code for loan ID: {}", loanId);
            return ResponseEntity.ok(BaseResponse.builder().data(updatedLoan).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in updateLoanPartyCode for loan ID: {} - {}",
                    loanId, e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Update Loan Party Code Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - updateLoanPartyCode"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());

        } catch (Exception e) {
            log.error("Unexpected error in updateLoanPartyCode for loan ID: {} - {}",
                    loanId, e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Update Loan Party Code Unexpected Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - updateLoanPartyCode"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().build());
        }
    }

    @GetMapping("/getBy/{transactionId}")
    public ResponseEntity getTransactionById(@PathVariable("transactionId") Long transactionId) {
        try {
            log.info("CirclePayAdminController - getTransactionById API called with transaction ID: {}", transactionId);
            TransactionDetailResponse response = circlePayAdminService.getTransactionDetail(transactionId);
            log.info("CirclePayAdminController - getTransactionById - Successfully fetched transaction details for ID: {}", transactionId);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("CirclePayAdminController - getTransactionById - ApplicationException for transaction ID: {} - Error: {}",
                    transactionId, e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Get Transaction By ID Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - getTransactionById"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (JsonProcessingException e) {
            log.error("CirclePayAdminController - getTransactionById - JSON Processing error for transaction ID: {} - Error: {}",
                    transactionId, e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Get Transaction By ID - JSON Processing Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - getTransactionById"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR.value()).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    /**
     * Update repayment schedule date and/or amount
     * @param request UpdateScheduleRequest containing repaymentScheduleId, scheduleOn date, and optional updatedAmount
     * @param actorId The admin user ID performing the update
     * @return Updated RepaymentSchedule object
     */
    @PostMapping("/updateSchedule")
    public ResponseEntity updateSchedule(@RequestBody UpdateScheduleRequest request, @RequestParam Long actorId) {
        try {
            log.info("CirclePayAdminController - updateSchedule API called with repaymentScheduleId: {}, scheduleOn: {}, updatedAmount: {}, actorId: {}",
                    request.getRepaymentScheduleId(), request.getScheduleOn(), request.getUpdatedAmount(), actorId);

            RepaymentSchedule response = circlePayAdminService.updateSchedule(request, actorId);

            log.info("CirclePayAdminController - updateSchedule - Successfully updated schedule ID: {} to date: {}",
                    request.getRepaymentScheduleId(), request.getScheduleOn());
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());

        } catch (ApplicationException e) {
            log.error("CirclePayAdminController - updateSchedule - ApplicationException for schedule ID: {} - Error: {}",
                    request.getRepaymentScheduleId(), e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Update Schedule Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - updateSchedule"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());

        } catch (Exception e) {
            log.error("CirclePayAdminController - updateSchedule - Unexpected error for schedule ID: {} - Error: {}",
                    request.getRepaymentScheduleId(), e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Update Schedule Unexpected Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - updateSchedule"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().build());
        }
    }

    /**
     * Update loan remarks
     * @param request UpdateRemarksRequest containing loanId and remarks
     * @param actorId The admin user ID performing the update
     * @return Updated Loan object
     */
    @PostMapping("/updateRemarks")
    public ResponseEntity updateRemarks(@RequestBody UpdateRemarksRequest request, @RequestParam Long actorId) {
        try {
            log.info("CirclePayAdminController - updateRemarks API called with loanId: {}, remarks: {}, actorId: {}",
                    request.getLoanId(), request.getRemarks(), actorId);

            // Validate request
            if (request.getLoanId() == null) {
                log.error("CirclePayAdminController - updateRemarks - Loan ID is null");
                throw new ApplicationException("Loan ID cannot be null", HttpStatus.BAD_REQUEST);
            }

            if (StringUtils.isBlank(request.getRemarks())) {
                log.error("CirclePayAdminController - updateRemarks - Remarks is empty or null for loan ID: {}", request.getLoanId());
                throw new ApplicationException("Remarks cannot be empty or null", HttpStatus.BAD_REQUEST);
            }

            // Delegate to AdminService to handle the business logic
            Loans updatedLoan = circlePayAdminService.updateLoanRemarks(request.getLoanId(), request.getRemarks(), actorId);

            log.info("CirclePayAdminController - updateRemarks - Successfully updated remarks for loan ID: {} by actor: {}",
                    request.getLoanId(), actorId);
            return ResponseEntity.ok(BaseResponse.builder().data(updatedLoan).build());

        } catch (ApplicationException e) {
            log.error("CirclePayAdminController - updateRemarks - ApplicationException for loan ID: {} - Error: {}",
                    request.getLoanId(), e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Update Loan Remarks Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - updateRemarks"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());

        } catch (Exception e) {
            log.error("CirclePayAdminController - updateRemarks - Unexpected error for loan ID: {} - Error: {}",
                    request.getLoanId(), e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Update Loan Remarks Unexpected Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - updateRemarks"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().build());
        }
    }

    /**
     * Mark a loan as reviewed by setting reviewedAt timestamp
     * @param loanId The loan ID to mark as reviewed
     * @param markReviewed Boolean flag - must be true to mark as reviewed
     * @return Success response with true if marked successfully
     */
    @PostMapping("/markReviewed")
    public ResponseEntity markReviewed(@RequestParam Long loanId, @RequestParam Boolean markReviewed) {
        try {
            log.info("CirclePayAdminController - markReviewed API called with loanId: {}, markReviewed: {}",
                    loanId, markReviewed);

            // Validate markReviewed is true
            if (markReviewed == null) {
                log.error("CirclePayAdminController - markReviewed - Invalid markReviewed value: {}", markReviewed);
                throw new ApplicationException("markReviewed must be true", HttpStatus.BAD_REQUEST);
            }

            // Mark loan as reviewed
            boolean result = circlePayAdminService.markLoanAsReviewed(loanId, markReviewed);

            log.info("CirclePayAdminController - markReviewed - Successfully marked loan ID: {} as reviewed", loanId);
            return ResponseEntity.ok(BaseResponse.builder().data(result).build());

        } catch (ApplicationException e) {
            log.error("CirclePayAdminController - markReviewed - ApplicationException for loan ID: {} - Error: {}",
                    loanId, e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Mark Loan Reviewed Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - markReviewed"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());

        } catch (Exception e) {
            log.error("CirclePayAdminController - markReviewed - Unexpected error for loan ID: {} - Error: {}",
                    loanId, e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "CirclePay Admin - Mark Loan Reviewed Unexpected Error",
                    e,
                    "production-server-1",
                    "Production",
                    "CirclePayAdminController - markReviewed"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().build());
        }
    }
}