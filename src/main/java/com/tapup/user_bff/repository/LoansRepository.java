package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.LineOfCredit;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.RepaymentSchedule;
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
public interface LoansRepository extends PagingAndSortingRepository<Loans, Long>, CrudRepository<Loans, Long>, LoansRepositoryCustom {

    @Query("select l " +
                    "from Loans l " +
                    "where (l.lenderId = :id or l.borrowerId = :id) " +
                    "and l.status in :statuses")
    Page<Loans> findLoansByIdAndStatuses(@Param("id") Long id, @Param("statuses") List<String> statuses, Pageable pageable);

    @Query("select l " +
                    "from Loans l " +
                    "where (l.lenderId in :userIds or l.borrowerId in :userIds) " +
                    "and l.status in :statuses")
    Page<Loans> findLoansByUserIdsAndStatuses(@Param("userIds") List<Long> userIds, @Param("statuses") List<String> statuses, Pageable pageable);

    Optional<Loans> findByLocId(Long locId);

    Optional<Loans> findBySubRefId(Integer subRefId);

    Optional<Loans> findByKey(String key);

    @Query("from Loans l where l.status = :status")
    public Page<Loans> findByStatus(@Param("status") String status, Pageable pageable);

    Optional<Loans> findByDecentroMandateId(String decentroMandateId);

    @Query("SELECT DISTINCT l.borrowerId FROM Loans l WHERE l.lenderId = :lenderId")
    Page<Long> findDistinctBorrowerIdsByLenderId(@Param("lenderId") Long lenderId, Pageable pageable);

    @Query("SELECT l FROM Loans l WHERE l.lenderId = :lenderId AND l.borrowerId = :borrowerId ORDER BY l.createdAt DESC")
    List<Loans> findLatestLoanByLenderAndBorrower(@Param("lenderId") Long lenderId, @Param("borrowerId") Long borrowerId, Pageable pageable);

    @Query("SELECT l FROM Loans l WHERE l.lenderId = :lenderId AND l.borrowerId IN :borrowerIds AND l.id IN " +
           "(SELECT MAX(l2.id) FROM Loans l2 WHERE l2.lenderId = :lenderId AND l2.borrowerId = l.borrowerId)")
    List<Loans> findLatestLoansByLenderAndBorrowers(@Param("lenderId") Long lenderId, @Param("borrowerIds") List<Long> borrowerIds);

    @Query("SELECT l FROM Loans l WHERE l.borrowerId = :borrowerId AND l.lenderId IN :lenderIds ORDER BY l.createdAt DESC")
    Page<Loans> findLatestLoanByBorrowerAndLenders(@Param("borrowerId") Long borrowerId, @Param("lenderIds") List<Long> lenderIds, Pageable pageable);

    @Query("SELECT l FROM Loans l WHERE " +
           "(l.lenderId = :userId OR l.borrowerId = :userId) " +
           "AND l.status IN :statuses " +
           "AND (:searchValue IS NULL OR :searchValue = '' OR " +
           "LOWER(l.borrowerName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.borrowerPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.borrowerBusinessName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerBusinessName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%')))")
    Page<Loans> findLoansByIdAndStatusesWithSearch(@Param("userId") Long userId, 
                                                   @Param("statuses") List<String> statuses, 
                                                   @Param("searchValue") String searchValue, 
                                                   Pageable pageable);

    @Query("SELECT l FROM Loans l WHERE " +
           "(l.lenderId = :userId OR l.borrowerId = :userId) " +
           "AND l.status IN :statuses " +
           "AND (:searchValue IS NULL OR :searchValue = '' OR " +
           "LOWER(l.borrowerName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.borrowerPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.borrowerBusinessName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerBusinessName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%'))) " +
           "AND (:setupStartDate IS NULL OR :setupEndDate IS NULL OR l.createdAt BETWEEN :setupStartDate AND :setupEndDate) " +
           "AND (:dueStartDate IS NULL OR :dueEndDate IS NULL OR l.dueDate BETWEEN :dueStartDate AND :dueEndDate)")
    Page<Loans> findLoansByIdAndStatusesWithSearch(@Param("userId") Long userId, 
                                                   @Param("statuses") List<String> statuses, 
                                                   @Param("searchValue") String searchValue,
                                                   @Param("setupStartDate") LocalDate setupStartDate,
                                                   @Param("setupEndDate") LocalDate setupEndDate,
                                                   @Param("dueStartDate") LocalDate dueStartDate,
                                                   @Param("dueEndDate") LocalDate dueEndDate,
                                                   Pageable pageable);

    @Query("SELECT l FROM Loans l WHERE " +
           "(l.lenderId IN :userIds OR l.borrowerId IN :userIds) " +
           "AND l.status IN :statuses " +
           "AND (:searchValue IS NULL OR :searchValue = '' OR " +
           "LOWER(l.borrowerName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.borrowerPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.borrowerBusinessName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerBusinessName) LIKE LOWER(CONCAT('%', :searchValue, '%')) OR " +
           "LOWER(l.lenderOwnerPhoneNumber) LIKE LOWER(CONCAT('%', :searchValue, '%'))) " +
           "AND (:setupStartDate IS NULL OR :setupEndDate IS NULL OR l.createdAt BETWEEN :setupStartDate AND :setupEndDate) " +
           "AND (:dueStartDate IS NULL OR :dueEndDate IS NULL OR l.dueDate BETWEEN :dueStartDate AND :dueEndDate) " +
           "AND (CASE WHEN :filterByApproval = true THEN (l.isApproved IS NOT NULL AND l.isApproved = false) ELSE true END)")
    Page<Loans> findLoansByUserIdsAndStatusesWithSearch(@Param("userIds") List<Long> userIds, 
                                                        @Param("statuses") List<String> statuses, 
                                                        @Param("searchValue") String searchValue,
                                                        @Param("setupStartDate") LocalDate setupStartDate,
                                                        @Param("setupEndDate") LocalDate setupEndDate,
                                                        @Param("dueStartDate") LocalDate dueStartDate,
                                                        @Param("dueEndDate") LocalDate dueEndDate,
                                                        @Param("filterByApproval") Boolean filterByApproval,
                                                        Pageable pageable);

    @Query("SELECT COUNT(l) FROM Loans l WHERE l.borrowerId = :borrowerId AND l.lenderId = :lenderId AND l.status IN :statuses")
    Long countLoansByBorrowerAndLenderAndStatuses(@Param("borrowerId") Long borrowerId, 
                                                  @Param("lenderId") Long lenderId, 
                                                  @Param("statuses") List<String> statuses);

}