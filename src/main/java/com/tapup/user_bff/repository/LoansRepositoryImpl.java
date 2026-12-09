package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.Loans;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Repository
@Slf4j
public class LoansRepositoryImpl implements LoansRepositoryCustom {

    private final EntityManager entityManager;

    public LoansRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Page<Loans> findLoansByUserIdsAndStatusesWithSearchCriteria(
            List<Long> userIds, 
            List<String> statuses, 
            String searchValue,
            LocalDate setupStartDate,
            LocalDate setupEndDate,
            LocalDate dueStartDate,
            LocalDate dueEndDate,
            Boolean filterByApproval,
            Pageable pageable,
            Boolean dashboard) {
        
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Loans> query = cb.createQuery(Loans.class);
        Root<Loans> loan = query.from(Loans.class);
        
        List<Predicate> predicates = new ArrayList<>();

        if(dashboard == Boolean.FALSE) {
            // User IDs condition
            Predicate userIdPredicate = cb.or(
                    loan.get("lenderId").in(userIds),
                    loan.get("borrowerId").in(userIds)
            );
            predicates.add(userIdPredicate);
        } else if(dashboard == Boolean.TRUE) {
            // User IDs condition - only lenderId
            Predicate userIdPredicate = loan.get("lenderId").in(userIds);
            predicates.add(userIdPredicate);

            // Approval filter condition
            if (filterByApproval != null && filterByApproval) {
                Predicate approvalPredicate = cb.and(
                        cb.isNotNull(loan.get("isApproved")),
                        cb.equal(loan.get("isApproved"), false)
                );
                predicates.add(approvalPredicate);
            } else if (filterByApproval != null && !filterByApproval) {
                // When filterByApproval is false, exclude loans where isApproved = false
                Predicate excludeUnapprovedPredicate = cb.or(
                        cb.isNull(loan.get("isApproved")),
                        cb.notEqual(loan.get("isApproved"), false)
                );
                predicates.add(excludeUnapprovedPredicate);
            }

        }


        // Status condition
        predicates.add(loan.get("status").in(statuses));
        
        // Search condition
        if (StringUtils.isNotBlank(searchValue)) {
            String searchPattern = "%" + searchValue.toLowerCase() + "%";
            Predicate searchPredicate = cb.or(
                cb.like(cb.lower(loan.get("borrowerName")), searchPattern),
                cb.like(cb.lower(loan.get("borrowerPhoneNumber")), searchPattern),
                cb.like(cb.lower(loan.get("borrowerBusinessName")), searchPattern),
                cb.like(cb.lower(loan.get("lenderName")), searchPattern),
                cb.like(cb.lower(loan.get("lenderPhoneNumber")), searchPattern),
                cb.like(cb.lower(loan.get("lenderOwnerName")), searchPattern),
                cb.like(cb.lower(loan.get("lenderOwnerBusinessName")), searchPattern),
                cb.like(cb.lower(loan.get("lenderOwnerPhoneNumber")), searchPattern)
            );
            predicates.add(searchPredicate);
        }
        
        // Setup date range condition
        if (setupStartDate != null && setupEndDate != null) {
            Date startDate = Date.from(setupStartDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Date endDate = Date.from(setupEndDate.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant());
            predicates.add(cb.between(loan.get("createdAt"), startDate, endDate));
        }
        
        // Due date range condition
        if (dueStartDate != null && dueEndDate != null) {
            predicates.add(cb.between(loan.get("dueDate"), dueStartDate, dueEndDate));
        }
        

        
        // Combine all predicates
        query.where(cb.and(predicates.toArray(new Predicate[0])));
        
        // Add ordering - non-null due dates first (latest first), then null due dates by oldest created
        query.orderBy(
//            cb.desc(cb.coalesce(loan.get("dueDate"), cb.literal(LocalDate.of(1900, 1, 1)))), // Non-null due dates first (desc), nulls become 1900-01-01 (comes last)
            cb.desc(loan.get("createdAt"))  // Within nulls (1900-01-01 values): oldest created first
        );
        
        // Create typed query
        TypedQuery<Loans> typedQuery = entityManager.createQuery(query);
        
        // Apply pagination
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        
        // Log query parameters (for debugging)
        log.info("Executing query with userIds: {}, statuses: {}, searchValue: {}, dashboard: {}, filterByApproval: {}, page: {}, size: {}", 
                 userIds, statuses, searchValue, dashboard, filterByApproval, pageable.getPageNumber(), pageable.getPageSize());
        
        // Get results
        List<Loans> results = typedQuery.getResultList();
        
        // Get total count for pagination
        long totalCount = getTotalCount(userIds, statuses, searchValue, setupStartDate, setupEndDate, 
                                       dueStartDate, dueEndDate, filterByApproval, dashboard);
        
        // Log result information
        log.info("Query executed successfully - Result size: {}, Total count: {}, Total pages: {}", 
                 results.size(), totalCount, (int) Math.ceil((double) totalCount / pageable.getPageSize()));
        
        return new PageImpl<>(results, pageable, totalCount);
    }
    
    private long getTotalCount(List<Long> userIds, List<String> statuses, String searchValue,
                              LocalDate setupStartDate, LocalDate setupEndDate,
                              LocalDate dueStartDate, LocalDate dueEndDate,
                              Boolean filterByApproval, Boolean dashboard) {
        
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Loans> loan = countQuery.from(Loans.class);
        
        List<Predicate> predicates = new ArrayList<>();
        
        // User IDs condition - match the main query logic
        if(dashboard == Boolean.FALSE) {
            // User IDs condition
            Predicate userIdPredicate = cb.or(
                    loan.get("lenderId").in(userIds),
                    loan.get("borrowerId").in(userIds)
            );
            predicates.add(userIdPredicate);
        } else if(dashboard == Boolean.TRUE) {
            // User IDs condition - only lenderId
            Predicate userIdPredicate = loan.get("lenderId").in(userIds);
            predicates.add(userIdPredicate);
        }
        
        // Status condition
        predicates.add(loan.get("status").in(statuses));
        
        // Search condition
        if (StringUtils.isNotBlank(searchValue)) {
            String searchPattern = "%" + searchValue.toLowerCase() + "%";
            Predicate searchPredicate = cb.or(
                cb.like(cb.lower(loan.get("borrowerName")), searchPattern),
                cb.like(cb.lower(loan.get("borrowerPhoneNumber")), searchPattern),
                cb.like(cb.lower(loan.get("borrowerBusinessName")), searchPattern),
                cb.like(cb.lower(loan.get("lenderName")), searchPattern),
                cb.like(cb.lower(loan.get("lenderPhoneNumber")), searchPattern),
                cb.like(cb.lower(loan.get("lenderOwnerName")), searchPattern),
                cb.like(cb.lower(loan.get("lenderOwnerBusinessName")), searchPattern),
                cb.like(cb.lower(loan.get("lenderOwnerPhoneNumber")), searchPattern)
            );
            predicates.add(searchPredicate);
        }
        
        // Setup date range condition
        if (setupStartDate != null && setupEndDate != null) {
            Date startDate = Date.from(setupStartDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Date endDate = Date.from(setupEndDate.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant());
            predicates.add(cb.between(loan.get("createdAt"), startDate, endDate));
        }
        
        // Due date range condition
        if (dueStartDate != null && dueEndDate != null) {
            predicates.add(cb.between(loan.get("dueDate"), dueStartDate, dueEndDate));
        }
        
        // Approval filter condition
        if (filterByApproval != null && filterByApproval) {
            Predicate approvalPredicate = cb.and(
                cb.isNotNull(loan.get("isApproved")),
                cb.equal(loan.get("isApproved"), false)
            );
            predicates.add(approvalPredicate);
        } else if (filterByApproval != null && !filterByApproval) {
            // When filterByApproval is false, exclude loans where isApproved = false
            Predicate excludeUnapprovedPredicate = cb.or(
                cb.isNull(loan.get("isApproved")),
                cb.notEqual(loan.get("isApproved"), false)
            );
            predicates.add(excludeUnapprovedPredicate);
        }
        
        // Combine all predicates and count
        countQuery.select(cb.count(loan));
        countQuery.where(cb.and(predicates.toArray(new Predicate[0])));
        
        return entityManager.createQuery(countQuery).getSingleResult();
    }
}