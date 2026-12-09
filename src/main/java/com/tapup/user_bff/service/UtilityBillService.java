package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.dto.UtilityBillTypeUpsertRequest;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UtilityBillService {

    private final BillCategoryRepository billCategoryRepository;
    private final UtilityBillAttributeRepository utilityBillAttributeRepository;
    private final UserUtilityBillRepository userUtilityBillRepository;
    private final LoansRepository loansRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public List<BillCategory> getAllActiveUtilityTypes() {
        return billCategoryRepository.findByIsActiveTrue();
    }

    public List<UtilityBillAttribute> getAttributesForUtilityType(Long utilityBillTypeId) {
        return utilityBillAttributeRepository.findByBillCategoryId(utilityBillTypeId);
    }

    @Transactional
    public UserUtilityBill createUserUtilityBill(Long userId, Long loanId,
                                                 Long billCategoryId, Long utilityBillTypeId,
                                                 Map<String, String> customerParams) throws JsonProcessingException {
        
        // Validate utility bill type exists
        BillCategory billCategory = billCategoryRepository.findById(utilityBillTypeId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid utility bill type"));

        // Check if user already has this utility bill type
        if (userUtilityBillRepository.existsByUserIdAndUtilityBillAttributeId(userId, utilityBillTypeId)) {
            throw new IllegalArgumentException("User already has this utility bill type");
        }

        // Create new user utility bill
        UserUtilityBill userUtilityBill = UserUtilityBill.builder()
                .billCategoryId(utilityBillTypeId)
                .utilityBillAttributeId(utilityBillTypeId)
                .customerParams(objectMapper.writeValueAsString(customerParams))
                .loanId(loanId)
                .userId(userId)
                .build();

        return userUtilityBillRepository.save(userUtilityBill);
    }

    public List<UserUtilityBill> getUserUtilityBills(Long userId) {
        return userUtilityBillRepository.findByUserId(userId);
    }

//    @Transactional
//    public void deactivateUserUtilityBill(Long userId, Long utilityBillTypeId) {
//        UserUtilityBill userUtilityBill = userUtilityBillRepository
//                .findByUserIdAndUtilityBillTypeIdAndIsActiveTrue(userId, utilityBillTypeId)
//                .orElseThrow(() -> new IllegalArgumentException("Utility bill not found"));
//
//        userUtilityBill.setIsActive(false);
//        userUtilityBill.setUpdatedAt(System.currentTimeMillis());
//        userUtilityBillRepository.save(userUtilityBill);
//    }

    @Transactional
    public void updateLoanId(Long userId, Long utilityBillTypeId, Long loanId) {
        UserUtilityBill userUtilityBill = userUtilityBillRepository
                .findByUserIdAndUtilityBillAttributeId(userId, utilityBillTypeId)
                .orElseThrow(() -> new IllegalArgumentException("Utility bill not found"));

        userUtilityBill.setLoanId(loanId);
        userUtilityBill.setUserId(userId);
        userUtilityBillRepository.save(userUtilityBill);
    }

    @Transactional
    public Loans createUtilityBillLoan(Long userId, Long loanId,
                                       Long billCategoryId, Long utilityBillTypeId,
                                       Map<String, String> customerParams) {
        
        // Get or create user utility bill
        UserUtilityBill userUtilityBill = userUtilityBillRepository
                .findByUserIdAndUtilityBillAttributeId(userId, utilityBillTypeId)
                .orElseGet(() -> {
                    try {
                        return createUserUtilityBill(userId, loanId, billCategoryId,  utilityBillTypeId, customerParams);
                    } catch (JsonProcessingException e) {
                        throw new RuntimeException(e);
                    }
                });

        // Get user and BBPS provider (lender)
        User borrower = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        
        // In a real implementation, you would get the BBPS provider from a configuration or service
        User lender = userRepository.findById(1L)  // Assuming BBPS provider has ID 1
                .orElseThrow(() -> new IllegalArgumentException("BBPS provider not found"));

        return loansRepository.findById(loanId).get();

    }

//    @Transactional
//    public void updateUtilityBillAmount(Long loanId, Double amount) {
//        Loans loan = loansRepository.findById(loanId)
//                .orElseThrow(() -> new IllegalArgumentException("Loan not found"));
//
//        if (loan.getLoanType() != LoanType.UTILITY) {
//            throw new IllegalArgumentException("Not a utility bill loan");
//        }
//
//        loan.setAmount(amount);
//        loan.setStatus(LoanStatus.ACTIVE);
//        loan.setUpdatedAt(System.currentTimeMillis());
//        loansRepository.save(loan);
//    }

    @Transactional
    public BillCategory upsertUtilityBillType(UtilityBillTypeUpsertRequest request) {
        // Try to find existing utility bill type by code
        BillCategory existingType = billCategoryRepository.findByCode(request.getCode())
                .orElse(null);

        if (existingType != null) {
            // Update existing type
            existingType.setName(request.getName());
            existingType.setDescription(request.getDescription());
            if (request.getIsActive() != null) {
                existingType.setIsActive(request.getIsActive());
            }
            return billCategoryRepository.save(existingType);
        } else {
            // Create new type
            BillCategory newType = BillCategory.builder()
                    .name(request.getName())
                    .code(request.getCode())
                    .description(request.getDescription())
                    .isActive(request.getIsActive() != null ? request.getIsActive() : false)
                    .build();
            return billCategoryRepository.save(newType);
        }
    }
} 