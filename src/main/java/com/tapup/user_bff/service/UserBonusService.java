package com.tapup.user_bff.service;

import com.tapup.user_bff.app_enum.BonusStatus;
import com.tapup.user_bff.app_enum.BonusPartnerType;
import com.tapup.user_bff.constants.ApplicationConstant;
import com.tapup.user_bff.dto.program.UserBonusDto;
import com.tapup.user_bff.dto.response.UserBonusResponse;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.program.PartnerProgramMaster;
import com.tapup.user_bff.model.program.UserBonus;
import com.tapup.user_bff.repository.RepaymentAttemptsRepository;
import com.tapup.user_bff.repository.UserBonusRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import java.util.concurrent.TimeUnit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.DataIntegrityViolationException;

@Slf4j
@Service
public class UserBonusService {

    private final UserBonusRepository userBonusRepository;
    private final PartnerProgramMasterService partnerProgramMasterService;
    private final LoanService loanService;
    private final RepaymentScheduleService repaymentScheduleService;
    private final RepaymentAttemptsRepository repaymentAttemptsRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    public UserBonusService(UserBonusRepository userBonusRepository, PartnerProgramMasterService partnerProgramMasterService, LoanService loanService, RepaymentScheduleService repaymentScheduleService, RepaymentAttemptsRepository repaymentAttemptsRepository) {
        this.userBonusRepository = userBonusRepository;
        this.partnerProgramMasterService = partnerProgramMasterService;
        this.loanService = loanService;
        this.repaymentScheduleService = repaymentScheduleService;
        this.repaymentAttemptsRepository = repaymentAttemptsRepository;
    }

    /**
     * Convert UserBonus entity to UserBonusDto
     * @param userBonus the UserBonus entity
     * @return UserBonusDto
     */
    private UserBonusDto convertToDto(UserBonus userBonus) {
        // Set bonusCondition based on programType and partnerType
        List<String> bonusCondition = new ArrayList<>();
        
        if ("PARTNER_PROGRAM".equals(userBonus.getProgramType())) {
            if (userBonus.getPartnerType() == BonusPartnerType.SUPPLIER) {
                bonusCondition.add("All Payments to be done via circlepay");
                bonusCondition.add("Transaction closed manually or cancelling mandate will cancel the bonus");
                bonusCondition.add("Any discrepancy found by circlepay will cancel the bonus. T&C apply.");
            } else if (userBonus.getPartnerType() == BonusPartnerType.BUYER) {
                bonusCondition.add("All Payments to be done via circlepay");
                bonusCondition.add("Transaction closed manually or cancelling mandate will cancel the bonus");
                bonusCondition.add("Complete 75% of payments on schedule");
                bonusCondition.add("Any discrepancy found by circlepay will cancel the bonus. T&C apply.");
            }
        } else if ("ONBOARDING_PROGRAM".equals(userBonus.getProgramType())) {
            bonusCondition.add("Complete user registration.");
            bonusCondition.add("Verify KYC documents.");
            bonusCondition.add("Make 5 successful transactions via circlepay.");
            bonusCondition.add("Any discrepancy found by circlepay will cancel the bonus. T&C apply.");
        }
        
        return UserBonusDto.builder()
                .id(userBonus.getId())
                .userId(userBonus.getUserId())
                .onboardedUserId(userBonus.getOnboardedUserId())
                .transactionCount(userBonus.getTransactionCount())
                .loanId(userBonus.getLoanId())
                .partnerProgramMasterId(userBonus.getPartnerProgramMasterId())
                .programType(userBonus.getProgramType())
                .partnerType(userBonus.getPartnerType())
                .amount(userBonus.getAmount())
                .bonusStatus(userBonus.getBonusStatus())
                .reason(userBonus.getReason())
                .isScratched(userBonus.getIsScratched())
                .maxDiscount(5000D)
                .bonusCondition(bonusCondition)
                .build();
    }

    /**
     * Convert list of UserBonus entities to list of UserBonusDto
     * @param userBonuses list of UserBonus entities
     * @return list of UserBonusDto
     */
    private List<UserBonusDto> convertToDtoList(List<UserBonus> userBonuses) {
        return userBonuses.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * Get all bonuses for a user
     * @param userId the user ID
     * @return List of user bonuses
     */
    public List<UserBonus> getUserBonuses(Long userId) {
        log.info("Getting all bonuses for user ID: {}", userId);
        List<UserBonus> bonuses = userBonusRepository.getByUserId(userId);
        log.info("Found {} bonuses for user ID: {}", bonuses.size(), userId);
        return bonuses;
    }

    /**
     * Get bonuses for a user by status
     * @param userId the user ID
     * @param bonusStatus the bonus status
     * @return List of user bonuses with specified status
     */
    public List<UserBonus> getUserBonusesByStatus(Long userId, BonusStatus bonusStatus) {
        log.info("Getting bonuses for user ID: {} with status: {}", userId, bonusStatus);
        List<UserBonus> bonuses = userBonusRepository.getByUserIdAndBonusStatus(userId, bonusStatus);
        log.info("Found {} bonuses for user ID: {} with status: {}", bonuses.size(), userId, bonusStatus);
        return bonuses;
    }

    /**
     * Get bonuses for a user by loan ID
     * @param userId the user ID
     * @param loanId the loan ID
     * @return List of user bonuses for specific loan
     */
    public List<UserBonus> getUserBonusesByLoanId(Long userId, Long loanId) {
        log.info("Getting bonuses for user ID: {} and loan ID: {}", userId, loanId);
        List<UserBonus> bonuses = userBonusRepository.getByUserIdAndLoanId(userId, loanId);
        log.info("Found {} bonuses for user ID: {} and loan ID: {}", bonuses.size(), userId, loanId);
        return bonuses;
    }

    /**
     * Get bonuses for a user by program type
     * @param userId the user ID
     * @param programType the program type
     * @return List of user bonuses for specific program type
     */
    public List<UserBonus> getUserBonusesByProgramType(Long userId, String programType) {
        log.info("Getting bonuses for user ID: {} and program type: {}", userId, programType);
        List<UserBonus> bonuses = userBonusRepository.getByUserIdAndProgramType(userId, programType);
        log.info("Found {} bonuses for user ID: {} and program type: {}", bonuses.size(), userId, programType);
        return bonuses;
    }

    /**
     * Get bonuses for a user by a list of statuses
     * @param userId the user ID
     * @param statuses the list of bonus statuses
     * @return List of user bonuses with specified statuses
     */
    public List<UserBonus> getUserBonusesByStatuses(Long userId, List<BonusStatus> statuses) {
        log.info("Getting bonuses for user ID: {} with statuses: {}", userId, statuses);
        List<UserBonus> bonuses = userBonusRepository.getByUserIdAndBonusStatuses(userId, statuses);
        log.info("Found {} bonuses for user ID: {} with statuses: {}", bonuses.size(), userId, statuses);
        return bonuses;
    }

    /**
     * Get bonuses for a user by a list of statuses with sum calculation
     * @param userId the user ID
     * @param statuses the list of bonus statuses
     * @return UserBonusResponse with bonuses list and status-wise sum
     */
    public UserBonusResponse getUserBonusesByStatusesWithSum(Long userId, List<BonusStatus> statuses) {
        log.info("Getting bonuses with sum for user ID: {} with statuses: {}", userId, statuses);
        List<UserBonus> bonuses = userBonusRepository.getByUserIdAndBonusStatuses(userId, statuses);
        
        // Get status-wise sum using efficient query
        List<Object[]> statusSumResults = userBonusRepository.getStatusWiseSumByUserId(userId);
        
        Map<String, BigDecimal> statusBonusSum = new HashMap<>();
        for (Object[] result : statusSumResults) {
            BonusStatus status = (BonusStatus) result[0];
            BigDecimal sum = (BigDecimal) result[1];
            statusBonusSum.put(status.name(), sum);
        }
        
        log.info("Found {} bonuses for user ID: {} with statuses: {}, status sums: {}", 
                bonuses.size(), userId, statuses, statusBonusSum);
        
        return UserBonusResponse.builder()
                .bonuses(convertToDtoList(bonuses))
                .statusBonusSum(statusBonusSum)
                .build();
    }

    /**
     * Get bonuses for a user by a list of statuses with sum calculation and pagination
     * @param userId the user ID
     * @param statuses the list of bonus statuses
     * @param page the page number (0-based)
     * @param size the page size
     * @return UserBonusResponse with bonuses list, status-wise sum, and pagination info
     */
    public UserBonusResponse getUserBonusesByStatusesWithSum(Long userId, List<BonusStatus> statuses, int page, int size) {

        List<BonusStatus> newStatus = new ArrayList<>();
        newStatus.add(BonusStatus.ACTIVE);
        newStatus.add(BonusStatus.PENDING);
        newStatus.add(BonusStatus.TRANSFERRED);
        newStatus.add(BonusStatus.USED);
        log.info("Getting bonuses with sum and pagination for user ID: {} with statuses: {}, page: {}, size: {}", 
                userId, newStatus, page, size);
        
        // Create pageable object
        Pageable pageable = PageRequest.of(page, size);
        
        // Get paginated bonuses
        Page<UserBonus> bonusPage = userBonusRepository.getByUserIdAndBonusStatuses(userId, newStatus, pageable);
        
        // Get status-wise sum using efficient query
        List<Object[]> statusSumResults = userBonusRepository.getStatusWiseSumByUserId(userId);
        
        Map<String, BigDecimal> statusBonusSum = new HashMap<>();
        for (Object[] result : statusSumResults) {
            BonusStatus status = (BonusStatus) result[0];
            BigDecimal sum = (BigDecimal) result[1];
            statusBonusSum.put(status.name(), sum);
        }
        
        log.info("Found {} bonuses for user ID: {} with statuses: {}, page: {}, size: {}, total elements: {}, status sums: {}", 
                bonusPage.getContent().size(), userId, statuses, page, size, bonusPage.getTotalElements(), statusBonusSum);
        
        return UserBonusResponse.builder()
                .bonuses(convertToDtoList(bonusPage.getContent()))
                .statusBonusSum(statusBonusSum)
                .totalElements(bonusPage.getTotalElements())
                .totalPages(bonusPage.getTotalPages())
                .currentPage(bonusPage.getNumber())
                .pageSize(bonusPage.getSize())
                .hasNext(bonusPage.hasNext())
                .hasPrevious(bonusPage.hasPrevious())
                .build();
    }

    /**
     * Create a new user bonus
     * @param userBonus the user bonus to create
     * @return the created user bonus
     */
    public UserBonus createUserBonus(UserBonus userBonus) {
        log.info("Creating user bonus for user ID: {}, loan ID: {}, amount: {}", 
                userBonus.getUserId(), userBonus.getLoanId(), userBonus.getAmount());
        UserBonus savedBonus = userBonusRepository.save(userBonus);
        log.info("Successfully created user bonus with ID: {}", savedBonus.getId());
        return savedBonus;
    }

    /**
     * Update user bonus status
     * @param bonusId the bonus ID
     * @param newStatus the new status
     * @return Optional containing the updated bonus if found
     */
    public Optional<UserBonus> updateBonusStatus(Long bonusId, BonusStatus newStatus) {
        log.info("Updating bonus status for bonus ID: {} to: {}", bonusId, newStatus);
        Optional<UserBonus> bonusOptional = userBonusRepository.findById(bonusId);
        
        if (bonusOptional.isPresent()) {
            UserBonus bonus = bonusOptional.get();
            bonus.setBonusStatus(newStatus);
            UserBonus updatedBonus = userBonusRepository.save(bonus);
            log.info("Successfully updated bonus status for bonus ID: {} to: {}", bonusId, newStatus);
            return Optional.of(updatedBonus);
        } else {
            log.warn("Bonus with ID: {} not found", bonusId);
            return Optional.empty();
        }
    }

    /**
     * Get user bonus by ID
     * @param bonusId the bonus ID
     * @return Optional containing the bonus if found
     */
    public Optional<UserBonus> getUserBonusById(Long bonusId) {
        log.info("Getting user bonus by ID: {}", bonusId);
        Optional<UserBonus> bonus = userBonusRepository.findById(bonusId);
        if (bonus.isPresent()) {
            log.info("Found bonus with ID: {}", bonusId);
        } else {
            log.info("Bonus with ID: {} not found", bonusId);
        }
        return bonus;
    }

    /**
     * Calculate total active bonus amount for a user
     * @param userId the user ID
     * @return total active bonus amount
     */
    public BigDecimal getTotalActiveBonusAmount(Long userId) {
        log.info("Calculating total active bonus amount for user ID: {}", userId);
        List<UserBonus> activeBonuses = getUserBonusesByStatus(userId, BonusStatus.ACTIVE);
        BigDecimal totalAmount = activeBonuses.stream()
                .map(UserBonus::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        log.info("Total active bonus amount for user ID: {} is: {}", userId, totalAmount);
        return totalAmount;
    }

    /**
     * Get active bonuses count for a user
     * @param userId the user ID
     * @return count of active bonuses
     */
    public long getActiveBonusesCount(Long userId) {
        log.info("Getting active bonuses count for user ID: {}", userId);
        List<UserBonus> activeBonuses = getUserBonusesByStatus(userId, BonusStatus.ACTIVE);
        log.info("Active bonuses count for user ID: {} is: {}", userId, activeBonuses.size());
        return activeBonuses.size();
    }

    /**
     * Create user bonus based on program type
     * @param userId the user ID
     * @param loanId the loan ID
     * @param programType the program type
     * @return the created user bonus or null if conditions not met
     */
    public void createUserBonus(Long userId, Long loanId, String programType, Long onboardedUserId) {
        log.info("Creating user bonus for user ID: {}, loan ID: {}, program type: {}", userId, loanId, programType);
        
        if ("PARTNER_PROGRAM".equals(programType)) {
            log.info("Processing PARTNER_PROGRAM bonus creation");
            
            // Fetch active partner programs
            List<PartnerProgramMaster> activePrograms = partnerProgramMasterService.findActiveProgramByType("PARTNER_PROGRAM");
            
            if (!activePrograms.isEmpty()) {
                // Fetch loan details
                Optional<Loans> loanOptional = loanService.getLoansById(loanId);
                if (loanOptional.isEmpty()) {
                    log.warn("Loan with ID: {} not found", loanId);
                }
                
                Loans loan = loanOptional.get();
                log.info("Found loan with ID: {}, amount: {}", loanId, loan.getLoanAmount());
                
                // Loop over active programs
                for (PartnerProgramMaster activeProgram : activePrograms) {
                    log.info("Processing active program: {} with partner type: {}",
                            activeProgram.getProgramType(), activeProgram.getPartnerType());
                    
                    UserBonus userBonus = null;
                    
                    if (BonusPartnerType.SUPPLIER.name().equals(activeProgram.getPartnerType())) {
                        log.info("Creating bonus for SUPPLIER (lender) with user id : {} and loan id : {} ", loan.getLenderId(), loan.getId());
                        userBonus = UserBonus.builder()
                                .userId(loan.getLenderId())
                                .loanId(loanId)
                                .partnerProgramMasterId(activeProgram.getId())
                                .programType(activeProgram.getProgramType())
                                .partnerType(BonusPartnerType.SUPPLIER)
                                .bonusStatus(BonusStatus.PENDING)
                                .onboardedUserId(onboardedUserId)
                                .transactionCount(null)
                                .build();
                                
                    } else if (BonusPartnerType.BUYER.name().equals(activeProgram.getPartnerType())) {
                        log.info("Creating bonus for BUYER (borrower) with user id : {} and loan id : {}", loan.getBorrowerId(), loan.getId() );
                        userBonus = UserBonus.builder()
                                .userId(loan.getBorrowerId())
                                .loanId(loanId)
                                .partnerProgramMasterId(activeProgram.getId())
                                .programType(activeProgram.getProgramType())
                                .partnerType(BonusPartnerType.BUYER)
                                .bonusStatus(BonusStatus.PENDING)
                                .onboardedUserId(onboardedUserId)
                                .transactionCount(null)
                                .build();
                    }
                    
                    if (userBonus != null) {
                        // Calculate bonus amount
                        BigDecimal bonusAmount = calculateBonusAmount(activeProgram, loan.getLoanAmount(), userBonus.getUserId());
                        userBonus.setAmount(bonusAmount);
                        userBonus.setIsScratched(Boolean.FALSE);
                        
                        // Save the user bonus
                        try {
                            UserBonus savedBonus = userBonusRepository.save(userBonus);
                            log.info("Created user bonus with ID: {} for user: {}, amount: {}", 
                                    savedBonus.getId(), savedBonus.getUserId(), savedBonus.getAmount());
                        } catch (DataIntegrityViolationException e) {
                            log.warn("Duplicate UserBonus creation prevented by database constraint for userId: {}, loanId: {}, programType: {}, partnerType: {}", 
                                    userBonus.getUserId(), loanId, programType, userBonus.getPartnerType());
                        }
                        
                    }
                }
                
                log.warn("No matching partner type found in active programs");

            } else {
                log.warn("No active PARTNER_PROGRAM found");
            }
            
        } else if ("ONBOARDING_PROGRAM".equals(programType)) {
            log.info("Processing ONBOARDING_PROGRAM bonus creation");
            
            List<PartnerProgramMaster> activePrograms = partnerProgramMasterService.findActiveProgramByType("ONBOARDING_PROGRAM");
            if (!activePrograms.isEmpty()) {
                PartnerProgramMaster program = activePrograms.get(0);
                log.info("Found active onboarding program: {}", program.getProgramType());
                // Example: create a UserBonus object for onboarding
                UserBonus userBonus = UserBonus.builder()
                        .userId(userId)
                        .loanId(loanId)
                        .partnerProgramMasterId(program.getId())
                        .programType(program.getProgramType())
                        .partnerType(null)
                        .bonusStatus(BonusStatus.PENDING)
                        .onboardedUserId(onboardedUserId)
                        .transactionCount(0)
                        .build();
                // Calculate bonus amount (using loan amount as 0 for onboarding, or adjust as needed)
                BigDecimal bonusAmount = calculateBonusAmount(program, BigDecimal.ZERO, userId);
                userBonus.setAmount(bonusAmount);
                userBonus.setIsScratched(Boolean.FALSE);
                try {
                    UserBonus savedBonus = userBonusRepository.save(userBonus);
                    log.info("Created onboarding user bonus with ID: {} for user: {}", savedBonus.getId(), savedBonus.getUserId());
                } catch (DataIntegrityViolationException e) {
                    log.warn("Duplicate UserBonus creation prevented by database constraint for userId: {}, loanId: {}, programType: {}", 
                            userId, loanId, programType);
                }
            } else {
                log.warn("No active ONBOARDING_PROGRAM found");
            }
        }
        
        // Placeholder return - replace with actual bonus creation logic
    }

    /**
     * Calculate bonus amount based on program settings and loan amount
     * @param activeProgram the active partner program
     * @param loanAmount the loan amount
     * @return calculated bonus amount
     */
    private BigDecimal calculateBonusAmount(PartnerProgramMaster activeProgram, BigDecimal loanAmount, Long userId) {
        log.info("Calculating bonus amount for program: {}, loan amount: {}, userId : {}",
                activeProgram.getProgramType(), loanAmount, userId);

        BigDecimal minPercentage = activeProgram.getMinPercentage();
        BigDecimal maxPercentage = activeProgram.getMaxPercentage();
        BigDecimal maxReward = activeProgram.getMaxRewardInRupees();

        // If min or max percentage is null, return max reward
        if (minPercentage == null || maxPercentage == null) {
            log.warn("Min or Max percentage is null. Returning max reward: {}", maxReward);
            return maxReward;
        }
        
        // Generate random percentage between min and max
        Random random = new Random();
        // Calculate random percentage
        BigDecimal randomPercentage = minPercentage.add(
                maxPercentage.subtract(minPercentage)
                        .multiply(BigDecimal.valueOf(random.nextDouble()))
        ).setScale(2, RoundingMode.HALF_UP);
        
        log.info("Random percentage generated: {}%", randomPercentage);
        
        // Calculate bonus amount
        BigDecimal calculatedAmount = loanAmount.multiply(randomPercentage)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        
        log.info("Calculated bonus amount: {}", calculatedAmount);
        
        // Check if calculated amount exceeds max reward
        if (calculatedAmount.compareTo(maxReward) > 0) {
            log.info("Calculated amount {} exceeds max reward {}, using max reward", calculatedAmount, maxReward);
            calculatedAmount = maxReward;
        }

        // Floor the calculated amount to remove decimal portion
        calculatedAmount = calculatedAmount.setScale(0, RoundingMode.FLOOR);

        log.info("Final bonus amount: {}", calculatedAmount);
        return calculatedAmount;
    }

    /**
     * Update the status of all UserBonus entries for a given loanId
     * @param loanId the loan ID
     * @param status the new BonusStatus
     */
    public void updateUserBonusStatusByLoanId(Long loanId, BonusStatus status) {
        log.info("Updating UserBonus status to {} for loanId: {}", status, loanId);
        List<UserBonus> bonuses = userBonusRepository.getByLoanId(loanId);
        if (bonuses == null || bonuses.isEmpty()) {
            log.info("No UserBonus entries found for loanId: {}", loanId);
            return;
        }
        for (UserBonus bonus : bonuses) {

            if (status == BonusStatus.ACTIVE) {
                if (bonus.getPartnerType() == BonusPartnerType.SUPPLIER) {
                    bonus.setBonusStatus(status);
                    bonus.setReason("Bonus Activated");
                    userBonusRepository.save(bonus);
                    log.info("Updated UserBonus id {} to status {} (SUPPLIER only)", bonus.getId(), status);
                } else if (bonus.getPartnerType() == BonusPartnerType.BUYER) {
                    int totalSchedules = repaymentScheduleService.getRepaymentsByLoanId(loanId).size();
                    int totalAttempts = repaymentAttemptsRepository.findByLoanId(loanId).size();
                    double percentage = totalAttempts == 0 ? 0 : (totalSchedules * 100.0 / totalAttempts);
                    if (percentage >= ApplicationConstant.BONUS_REPAYMENT_THRESHOLD * 100) {
                        bonus.setBonusStatus(status);
                        bonus.setReason("Bonus Activated");
                        log.info("BUYER bonus activated: {}% of repayments was paid on time", percentage);
                    } else {
                        bonus.setBonusStatus(BonusStatus.CANCELLED);
                        bonus.setReason(String.format("%.2f%% of repayments was paid on time", percentage));
                        log.info("BUYER bonus cancelled: only {}% of repayments was paid on time", percentage);
                    }
                    userBonusRepository.save(bonus);
                }
            } else if (status == BonusStatus.CANCELLED) {

                // Only update if current status is not ACTIVE, USED, or PARTIALLY_USED
                if (bonus.getBonusStatus() == BonusStatus.ACTIVE
                        || bonus.getBonusStatus() == BonusStatus.USED
                        || bonus.getBonusStatus() == BonusStatus.TRANSFERRED
                        || bonus.getBonusStatus() == BonusStatus.PARTIALLY_USED) {
                    log.info("Skipping UserBonus id {} as it is already in status {}", bonus.getId(), bonus.getBonusStatus());
                    continue;
                }

                bonus.setBonusStatus(status);
                bonus.setReason("Transaction was cancelled / paid manually");
                userBonusRepository.save(bonus);
                log.info("Updated UserBonus id {} to status {} (CANCELLED)", bonus.getId(), status);
            } else {
                bonus.setBonusStatus(status);
                userBonusRepository.save(bonus);
                log.info("Updated UserBonus id {} to status {}", bonus.getId(), status);
            }
        }
    }

    /**
     * Update onboarding bonus status based on transaction progress
     * @param onboardedUserId the onboarded user ID
     */
    public void updateOnboardingBonusStatus(Long onboardedUserId) {
        log.info("Updating onboarding bonus status for onboarded user ID: {}", onboardedUserId);
            // Check for PENDING status only if no DRAFT found
            Optional<UserBonus> pendingBonusOptional = userBonusRepository
                    .findByOnboardedUserIdAndProgramTypeAndBonusStatus(onboardedUserId, "ONBOARDING_PROGRAM", BonusStatus.PENDING);

            if (pendingBonusOptional.isPresent()) {
                UserBonus pendingBonus = pendingBonusOptional.get();
                int currentTransactionCount = pendingBonus.getTransactionCount() != null ? pendingBonus.getTransactionCount() : 0;

                if (currentTransactionCount >= 5) {
                    pendingBonus.setBonusStatus(BonusStatus.ACTIVE);
                    userBonusRepository.save(pendingBonus);
                    log.info("Updated PENDING bonus to ACTIVE for user: {} (transaction count: {})", onboardedUserId, currentTransactionCount);
                } else {
                    pendingBonus.setTransactionCount(currentTransactionCount + 1);
                    userBonusRepository.save(pendingBonus);
                    log.info("Incremented transaction count to {} for user: {}", currentTransactionCount + 1, onboardedUserId);
                }
            } else {
                log.info("No onboarding bonus found in DRAFT or PENDING status for user: {}", onboardedUserId);
            }
    }
} 