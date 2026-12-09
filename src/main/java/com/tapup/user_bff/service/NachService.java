package com.tapup.user_bff.service;

import com.tapup.user_bff.app_enum.LoanStatus;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.request.NachConnectRequest;
import com.tapup.user_bff.dto.request.ScheduleRequest;
import com.tapup.user_bff.dto.response.ScheduleResponse;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.Nach;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.repository.NachRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.text.ParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.fasterxml.jackson.core.JsonProcessingException;

import static com.tapup.user_bff.constants.ApplicationConstant.BBPS_SYSTEM_PHONE;

@Slf4j
@Service
public class NachService {

    private final NachRepository nachRepository;
    private final PaymentService paymentService;
    private final UserService userService;
    private final LoanService loanService;

    @Autowired
    public NachService(NachRepository nachRepository, PaymentService paymentService,
                       UserService userService, LoanService loanService) {
        this.nachRepository = nachRepository;
        this.paymentService = paymentService;
        this.userService = userService;
        this.loanService = loanService;
    }

    /**
     * Get Nach by ID
     * @param nachId the Nach ID
     * @return Optional containing the Nach if found
     */
    public Optional<Nach> getNachById(Long nachId) {
        log.info("Getting Nach by ID: {}", nachId);
        return nachRepository.findById(nachId);
    }

    /**
     * Save Nach object
     * @param nach the Nach object to save
     * @return saved Nach object  
     */
    public Nach saveNachObj(Nach nach) {
        log.info("Saving Nach object with ID: {}", nach.getId());
        return nachRepository.save(nach);
    }

    /**
     * Get Nach by parameters with pagination
     * @param userId the user ID
     * @param params parameters including pageNumber and pageSize
     * @return List of Nach objects
     */
    public List<Nach> getNachByParams(Long userId, Map<String, String> params) {
        log.info("Getting Nach by params for user ID: {}", userId);

        int pageNumber = Integer.parseInt(params.get("pageNumber"));
        int pageSize = Integer.parseInt(params.get("pageSize"));

        Sort sort = Sort.by(Sort.Order.desc("createdAt"));
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        List<String> statuses = Arrays.asList("ACTIVE", "CANCELLED", "FAILED", "PAUSED", "PAID");

        Page<Nach> nachPage = nachRepository.findNachByIdAndStatuses(userId, statuses, pageable);
        if(nachPage == null)
            return null;
        return nachPage.getContent();
    }

    /**
     * Get Nach by multiple user IDs with parameters
     * @param userIds list of user IDs
     * @param params parameters including pageNumber and pageSize
     * @return List of Nach objects
     */
    public List<Nach> getNachByUserIds(List<Long> userIds, Map<String, String> params) {
        log.info("Getting Nach by user IDs: {} with params", userIds);

        int pageNumber = Integer.parseInt(params.get("pageNumber"));
        int pageSize = Integer.parseInt(params.get("pageSize"));

        Sort sort = Sort.by(Sort.Order.desc("createdAt"));
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        List<String> statuses = Arrays.asList("ACTIVE", "CANCELLED", "FAILED", "PAUSED", "PAID");

        Page<Nach> nachPage = nachRepository.findNachByUserIdsAndStatuses(userIds, statuses, pageable);
        if(nachPage == null)
            return null;
        return nachPage.getContent();
    }


    /**
     * Get Nach by key
     * @param key the unique key
     * @return Optional containing the Nach if found
     */
    public Optional<Nach> getNachByKey(String key) {
        log.info("Getting Nach by key: {}", key);
        return nachRepository.findByKey(key);
    }

    /**
     * Get Nach by status with pagination
     * @param status the status to filter by
     * @param pageable pagination parameters
     * @return Page of Nach objects
     */
    public Page<Nach> getNachByStatus(String status, Pageable pageable) {
        log.info("Getting Nach by status: {}", status);
        return nachRepository.findByStatus(status, pageable);
    }

    /**
     * Create new Nach
     * @param nach the Nach object to create
     * @return created Nach object
     */
    public Nach createNach(Nach nach) throws ApplicationException {
        log.info("Creating new Nach");
        try {
            return nachRepository.save(nach);
        } catch (Exception e) {
            log.error("Error creating Nach: {}", e.getMessage());
            throw new ApplicationException("Failed to create Nach", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update existing Nach
     * @param nachId the Nach ID to update
     * @param nach the updated Nach object
     * @return updated Nach object
     */
    public Nach updateNach(Long nachId, Nach nach) throws ApplicationException {
        log.info("Updating Nach with ID: {}", nachId);
        Optional<Nach> existingNach = nachRepository.findById(nachId);
        if (existingNach.isEmpty()) {
            throw new ApplicationException("Nach not found", HttpStatus.NOT_FOUND);
        }
        nach.setId(nachId);
        return nachRepository.save(nach);
    }

    /**
     * Create Nach schedule
     * @param request the Schedule request
     * @param loggedInUserId the user ID
     * @return ScheduleResponse
     */
    public ScheduleResponse createNachSchedule(ScheduleRequest request, Long loggedInUserId) throws ApplicationException, ParseException, JsonProcessingException {
        log.info("Creating Nach schedule for user: {} ", loggedInUserId);

        User lender = null;
        User borrower = null;

        if(request.getAction().equalsIgnoreCase("receive"))
            lender = userService.findById(loggedInUserId);
        else if(request.getAction().equalsIgnoreCase("pay")) {
            borrower = userService.findById(loggedInUserId);
        }

        if(request.getAction().equalsIgnoreCase("receive")) {
            if (request.getIsBbpsPayment() == null || request.getIsBbpsPayment().equals(Boolean.FALSE))
                borrower = userService.findByPhoneNumber(request.getPhoneNumber());
            else
                borrower = userService.findByPhoneNumber(BBPS_SYSTEM_PHONE);

            if (borrower == null) {
                borrower = userService.createUser(request.getPhoneNumber(), null, null);
            }
        }

        else if(request.getAction().equalsIgnoreCase("pay")) {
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

        Optional<Nach> optionalNach = findByUserIdAndStatus(borrower.getId(), LoanStatus.ACTIVE.name());
        ScheduleResponse scheduleResponse = null;


        if(optionalNach.isEmpty()) {
            scheduleResponse = paymentService.initiateCashfreeNachSchedule(request, lender, borrower, PartnerEnum.CASHFREE);

            scheduleResponse.setIsNash(Boolean.TRUE);
            scheduleResponse.setIsNashActive(Boolean.FALSE);
            
            // Create Nach entity from response
            if (scheduleResponse.getLoanId() != null) {
                // Fetch loan details from LoanService
                Optional<Loans> loanOptional = loanService.getLoansById(scheduleResponse.getLoanId());
                
                if (loanOptional.isPresent()) {
                    Loans loan = loanOptional.get();
                    
                    // Create Nach object with common attributes from loan
                    Nach nach = Nach.builder()
                            .userId(borrower.getId())
                            .status(LoanStatus.INITIALIZED.name())
                            .planId(loan.getPlanId())
                            .subscriptionId(loan.getSubscriptionId())
                            .subRefId(loan.getSubRefId())
                            .partner(loan.getPartner())
                            .qrAuthData(loan.getQrAuthData())
                            .linkAuthData(loan.getLinkAuthData())
                            .key(scheduleResponse.getKey())
                            .build();

                    // Save Nach entity
                    Nach savedNach = nachRepository.save(nach);
                    log.info("Nach entity created successfully with ID: {}", savedNach.getId());
                    
                    // Update loan's circlePayNachId
                    loan.setCirclePayNachId(savedNach.getId());
                    loanService.saveLoansObj(loan);
                    log.info("Updated loan ID: {} with circlePayNachId: {}", loan.getId(), savedNach.getId());
                }
            }
        } else {
            // Use existing active Nach to create new loan
            Nach existingNach = optionalNach.get();
            log.info("Found existing active Nach with ID: {} for user: {}", existingNach.getId(), borrower.getId());
            
            // Create loan using active Nach
            Loans createdLoan = paymentService.createLoansByActiveNach(existingNach, lender, borrower, request);
            
            // Create ScheduleResponse from created loan
            scheduleResponse = ScheduleResponse.builder()
                    .loanId(createdLoan.getId())
                    .key(createdLoan.getKey())
                    .partner(createdLoan.getPartner().name())
                    .locId(createdLoan.getLocId())
                    .isNash(Boolean.TRUE)
                    .isNashActive(Boolean.TRUE)
                    .build();
            
            log.info("Loan created successfully using existing Nach. Loan ID: {}, Nach ID: {}", 
                    createdLoan.getId(), existingNach.getId());
        }

        log.info("Nach schedule created successfully for user: {} with response: {}", loggedInUserId, scheduleResponse);
        
        return scheduleResponse;
    }

    /**
     * Find Nach by user ID and status
     * @param userId the user ID
     * @param status the status to filter by
     * @return List of Nach objects
     */
    public Optional<Nach> findByUserIdAndStatus(Long userId, String status) {
        log.info("Finding Nach by user ID: {} and status: {}", userId, status);
        return nachRepository.findByUserIdAndStatus(userId, status);
    }

    /**
     * Initiate Cashfree Nach Setup
     * @param request the Nach Connect request
     * @param loggedInUserId the user ID
     * @return ScheduleResponse
     */
    public ScheduleResponse initiateCashfreeNachSetup(NachConnectRequest request, Long loggedInUserId) throws ApplicationException, ParseException, JsonProcessingException {
        log.info("Initiating Cashfree Nach setup for user: {}", loggedInUserId);

        // Find the borrower user
        User borrower = userService.findById(loggedInUserId);
        if (borrower == null) {
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);
        }

        // Set default partner to CASHFREE for Nach setup
        PartnerEnum partnerEnum = PartnerEnum.CASHFREE;

        // Call PaymentService initiateCashfreeNachSetup
        ScheduleResponse scheduleResponse = paymentService.initiateCashfreeNachSetup(request, borrower, partnerEnum);

        // Create Nach entity from response if subscription details are available
        if (scheduleResponse != null && scheduleResponse.getAuthLink() != null) {
            Nach nach = Nach.builder()
                    .userId(borrower.getId())
                    .status(LoanStatus.INITIALIZED.name())
                    .partner(PartnerEnum.CASHFREE)
                    .partner(partnerEnum)
                    .build();

            // Save Nach entity
            Nach savedNach = nachRepository.save(nach);
            log.info("Nach setup entity created successfully with ID: {}", savedNach.getId());

            // Set Nach details in response
            scheduleResponse.setIsNash(Boolean.TRUE);
            scheduleResponse.setIsNashActive(Boolean.FALSE);
        }

        log.info("Nach setup completed successfully for user: {} with response: {}", loggedInUserId, scheduleResponse);
        return scheduleResponse;
    }
}