package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.LenderUserMapping;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
@Slf4j
public class LenderUserMappingRepositoryImpl implements LenderUserMappingRepositoryCustom {

    private final EntityManager entityManager;

    public LenderUserMappingRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Page<LenderUserMapping> findWithSearchCriteria(
            Long lenderId,
            Long borrowerId,
            String borrowerPhoneNumber,
            String borrowerName,
            String borrowerBusinessName,
            String borrowerOwnBusinessName,
            String lenderName,
            String lenderPhoneNumber,
            String searchValue,
            Pageable pageable) {
        
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<LenderUserMapping> query = cb.createQuery(LenderUserMapping.class);
        Root<LenderUserMapping> mapping = query.from(LenderUserMapping.class);
        
        List<Predicate> predicates = new ArrayList<>();

        // Specific field conditions
        if (lenderId != null) {
            predicates.add(cb.equal(mapping.get("lenderId"), lenderId));
        }
        
        if (borrowerId != null) {
            predicates.add(cb.equal(mapping.get("borrowerId"), borrowerId));
        }
        
        if (StringUtils.isNotBlank(borrowerPhoneNumber)) {
            predicates.add(cb.equal(mapping.get("borrowerPhoneNumber"), borrowerPhoneNumber));
        }
        
        if (StringUtils.isNotBlank(borrowerName)) {
            predicates.add(cb.equal(mapping.get("borrowerName"), borrowerName));
        }
        
        if (StringUtils.isNotBlank(borrowerBusinessName)) {
            predicates.add(cb.equal(mapping.get("borrowerBusinessName"), borrowerBusinessName));
        }
        
        if (StringUtils.isNotBlank(borrowerOwnBusinessName)) {
            predicates.add(cb.equal(mapping.get("borrowerOwnBusinessName"), borrowerOwnBusinessName));
        }
        
        if (StringUtils.isNotBlank(lenderName)) {
            predicates.add(cb.equal(mapping.get("lenderName"), lenderName));
        }
        
        if (StringUtils.isNotBlank(lenderPhoneNumber)) {
            predicates.add(cb.equal(mapping.get("lenderPhoneNumber"), lenderPhoneNumber));
        }

        // General search condition (LIKE search across multiple fields)
        if (StringUtils.isNotBlank(searchValue)) {
            String searchPattern = "%" + searchValue.toLowerCase() + "%";
            Predicate searchPredicate = cb.or(
                cb.like(cb.lower(mapping.get("borrowerName")), searchPattern),
                cb.like(cb.lower(mapping.get("borrowerPhoneNumber")), searchPattern),
                cb.like(cb.lower(mapping.get("borrowerBusinessName")), searchPattern),
                cb.like(cb.lower(mapping.get("borrowerOwnBusinessName")), searchPattern),
                cb.like(cb.lower(mapping.get("lenderName")), searchPattern),
                cb.like(cb.lower(mapping.get("lenderPhoneNumber")), searchPattern)
            );
            predicates.add(searchPredicate);
        }

        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(cb.desc(mapping.get("createdAt")));

        // Count query for pagination
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<LenderUserMapping> countRoot = countQuery.from(LenderUserMapping.class);
        countQuery.select(cb.count(countRoot));
        countQuery.where(predicates.toArray(new Predicate[0]));
        
        Long totalCount = entityManager.createQuery(countQuery).getSingleResult();

        // Main query with pagination
        TypedQuery<LenderUserMapping> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());

        List<LenderUserMapping> results = typedQuery.getResultList();
        
        return new PageImpl<>(results, pageable, totalCount);
    }

    @Override
    public List<LenderUserMapping> findByFieldLike(String fieldName, String value) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<LenderUserMapping> query = cb.createQuery(LenderUserMapping.class);
        Root<LenderUserMapping> mapping = query.from(LenderUserMapping.class);
        
        String searchPattern = "%" + value.toLowerCase() + "%";
        Predicate likePredicate = cb.like(cb.lower(mapping.get(fieldName)), searchPattern);
        
        query.where(likePredicate);
        query.orderBy(cb.desc(mapping.get("createdAt")));
        
        return entityManager.createQuery(query).getResultList();
    }

    @Override
    public List<LenderUserMapping> findByFieldEquals(String fieldName, Object value) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<LenderUserMapping> query = cb.createQuery(LenderUserMapping.class);
        Root<LenderUserMapping> mapping = query.from(LenderUserMapping.class);
        
        Predicate equalPredicate = cb.equal(mapping.get(fieldName), value);
        
        query.where(equalPredicate);
        query.orderBy(cb.desc(mapping.get("createdAt")));
        
        return entityManager.createQuery(query).getResultList();
    }

    @Override
    public List<LenderUserMapping> findByFieldNotEquals(String fieldName, Object value) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<LenderUserMapping> query = cb.createQuery(LenderUserMapping.class);
        Root<LenderUserMapping> mapping = query.from(LenderUserMapping.class);
        
        Predicate notEqualPredicate = cb.notEqual(mapping.get(fieldName), value);
        
        query.where(notEqualPredicate);
        query.orderBy(cb.desc(mapping.get("createdAt")));
        
        return entityManager.createQuery(query).getResultList();
    }

    @Override
    public Page<LenderUserMapping> findByLenderIdWithSearch(Long lenderId, String searchValue, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        
        // Main query
        CriteriaQuery<LenderUserMapping> query = cb.createQuery(LenderUserMapping.class);
        Root<LenderUserMapping> mapping = query.from(LenderUserMapping.class);
        
        List<Predicate> predicates = new ArrayList<>();
        
        // Add lenderId filter
        predicates.add(cb.equal(mapping.get("lenderId"), lenderId));
        
        // Add search filter if searchValue is provided
        if (StringUtils.isNotBlank(searchValue)) {
            String searchPattern = "%" + searchValue.toLowerCase() + "%";
            Predicate searchPredicate = cb.or(
                cb.like(cb.lower(mapping.get("borrowerName")), searchPattern),
                cb.like(cb.lower(mapping.get("borrowerPhoneNumber")), searchPattern),
                cb.like(cb.lower(mapping.get("borrowerBusinessName")), searchPattern),
                cb.like(cb.lower(mapping.get("borrowerOwnBusinessName")), searchPattern)
            );
            predicates.add(searchPredicate);
        }
        
        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(cb.desc(mapping.get("createdAt")));

        // Count query for pagination - create separate predicates
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<LenderUserMapping> countRoot = countQuery.from(LenderUserMapping.class);
        countQuery.select(cb.count(countRoot));
        
        List<Predicate> countPredicates = new ArrayList<>();
        
        // Add lenderId filter for count query
        countPredicates.add(cb.equal(countRoot.get("lenderId"), lenderId));
        
        // Add search filter for count query if searchValue is provided
        if (StringUtils.isNotBlank(searchValue)) {
            String searchPattern = "%" + searchValue.toLowerCase() + "%";
            Predicate searchPredicate = cb.or(
                cb.like(cb.lower(countRoot.get("borrowerName")), searchPattern),
                cb.like(cb.lower(countRoot.get("borrowerPhoneNumber")), searchPattern),
                cb.like(cb.lower(countRoot.get("borrowerBusinessName")), searchPattern),
                cb.like(cb.lower(countRoot.get("borrowerOwnBusinessName")), searchPattern)
            );
            countPredicates.add(searchPredicate);
        }
        
        countQuery.where(countPredicates.toArray(new Predicate[0]));
        
        Long totalCount = entityManager.createQuery(countQuery).getSingleResult();

        // Main query with pagination
        TypedQuery<LenderUserMapping> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());

        List<LenderUserMapping> results = typedQuery.getResultList();
        
        return new PageImpl<>(results, pageable, totalCount);
    }
}