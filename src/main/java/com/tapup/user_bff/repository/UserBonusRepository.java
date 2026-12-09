package com.tapup.user_bff.repository;

import com.tapup.user_bff.app_enum.BonusStatus;
import com.tapup.user_bff.model.program.UserBonus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserBonusRepository extends PagingAndSortingRepository<UserBonus, Long>, CrudRepository<UserBonus, Long> {

    /**
     * Find all bonuses by user ID
     * @param userId the user ID
     * @return List of user bonuses
     */
    @Query("SELECT ub FROM UserBonus ub WHERE ub.userId = :userId ORDER BY ub.createdAt DESC")
    List<UserBonus> getByUserId(@Param("userId") Long userId);

    /**
     * Find bonuses by user ID and bonus status
     * @param userId the user ID
     * @param bonusStatus the bonus status
     * @return List of user bonuses with specified status
     */
    @Query("SELECT ub FROM UserBonus ub WHERE ub.userId = :userId AND ub.bonusStatus = :bonusStatus ORDER BY ub.createdAt DESC")
    List<UserBonus> getByUserIdAndBonusStatus(@Param("userId") Long userId, @Param("bonusStatus") BonusStatus bonusStatus);

    /**
     * Find bonuses by user ID and loan ID
     * @param userId the user ID
     * @param loanId the loan ID
     * @return List of user bonuses for specific loan
     */
    @Query("SELECT ub FROM UserBonus ub WHERE ub.userId = :userId AND ub.loanId = :loanId ORDER BY ub.createdAt DESC")
    List<UserBonus> getByUserIdAndLoanId(@Param("userId") Long userId, @Param("loanId") Long loanId);

    /**
     * Find bonuses by user ID and program type
     * @param userId the user ID
     * @param programType the program type
     * @return List of user bonuses for specific program type
     */
    @Query("SELECT ub FROM UserBonus ub WHERE ub.userId = :userId AND ub.programType = :programType ORDER BY ub.createdAt DESC")
    List<UserBonus> getByUserIdAndProgramType(@Param("userId") Long userId, @Param("programType") String programType);

    /**
     * Find bonuses by loan ID
     * @param loanId the loan ID
     * @return List of user bonuses for specific loan
     */
    @Query("SELECT ub FROM UserBonus ub WHERE ub.loanId = :loanId ORDER BY ub.createdAt DESC")
    List<UserBonus> getByLoanId(@Param("loanId") Long loanId);

    /**
     * Find bonuses by user ID and a list of bonus statuses
     * @param userId the user ID
     * @param bonusStatuses the list of bonus statuses
     * @return List of user bonuses with specified statuses
     */
    @Query("SELECT ub FROM UserBonus ub WHERE ub.userId = :userId AND ub.bonusStatus IN :bonusStatuses ORDER BY ub.createdAt DESC")
    List<UserBonus> getByUserIdAndBonusStatuses(@Param("userId") Long userId, @Param("bonusStatuses") List<BonusStatus> bonusStatuses);

    /**
     * Find bonuses by user ID and a list of bonus statuses with pagination
     * @param userId the user ID
     * @param bonusStatuses the list of bonus statuses
     * @param pageable pagination parameters
     * @return Page of user bonuses with specified statuses ordered by ACTIVE, PENDING, USED
     */
    @Query("SELECT ub FROM UserBonus ub WHERE ub.userId = :userId AND ub.bonusStatus IN :bonusStatuses " +
           "ORDER BY CASE ub.bonusStatus " +
           "WHEN 'ACTIVE' THEN 1 " +
           "WHEN 'PENDING' THEN 2 " +
           "WHEN 'USED' THEN 3 " +
           "ELSE 4 END, ub.createdAt DESC")
    Page<UserBonus> getByUserIdAndBonusStatuses(@Param("userId") Long userId, @Param("bonusStatuses") List<BonusStatus> bonusStatuses, Pageable pageable);

    /**
     * Get status-wise sum of bonus amounts for a user
     * @param userId the user ID
     * @return Map of status to sum of amounts
     */
    @Query("SELECT ub.bonusStatus, SUM(ub.amount) FROM UserBonus ub WHERE ub.userId = :userId GROUP BY ub.bonusStatus")
    List<Object[]> getStatusWiseSumByUserId(@Param("userId") Long userId);

    /**
     * Find onboarding bonus by onboarded user ID, program type and status
     * @param onboardedUserId the onboarded user ID
     * @param programType the program type
     * @param bonusStatus the bonus status
     * @return Optional containing the user bonus if found
     */
    @Query("SELECT ub FROM UserBonus ub WHERE ub.onboardedUserId = :onboardedUserId AND ub.programType = :programType AND ub.bonusStatus = :bonusStatus")
    Optional<UserBonus> findByOnboardedUserIdAndProgramTypeAndBonusStatus(@Param("onboardedUserId") Long onboardedUserId, 
                                                                            @Param("programType") String programType, 
                                                                            @Param("bonusStatus") BonusStatus bonusStatus);

    List<UserBonus> findByUserIdAndLoanIdAndProgramType(Long userId, Long loanId, String programType);

    @Query("SELECT ub FROM UserBonus ub WHERE DATE(ub.updatedAt) = :today AND ub.bonusStatus = :bonusStatus AND ub.isScratched = true")
    List<UserBonus> findTodaysActiveScratchedBonuses(@Param("today") LocalDate today, @Param("bonusStatus") BonusStatus bonusStatus);
}