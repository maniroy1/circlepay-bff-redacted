package com.tapup.user_bff.controller;

import com.tapup.user_bff.dto.UtilityBillTypeUpsertRequest;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.service.UtilityBillService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/utility-bills")
@RequiredArgsConstructor
public class UtilityBillController {

    private final UtilityBillService utilityBillService;

    @PostMapping("/types")
    public ResponseEntity<BillCategory> upsertUtilityBillType(
            @RequestBody UtilityBillTypeUpsertRequest request) {
        return ResponseEntity.ok(utilityBillService.upsertUtilityBillType(request));
    }

    @GetMapping("/types")
    public ResponseEntity<List<BillCategory>> getAllUtilityTypes() {
        return ResponseEntity.ok(utilityBillService.getAllActiveUtilityTypes());
    }

    @GetMapping("/types/{typeId}/attributes")
    public ResponseEntity<List<UtilityBillAttribute>> getUtilityTypeAttributes(
            @PathVariable Long typeId) {
        return ResponseEntity.ok(utilityBillService.getAttributesForUtilityType(typeId));
    }

    @PostMapping("/users/{userId}/subscribe")
    public ResponseEntity<Loans> subscribeToUtilityBill(
            @PathVariable Long userId,
            @PathVariable Long loanId,
            @RequestParam Long billCategoryId,
            @RequestParam Long utilityBillTypeId,
            @RequestBody Map<String,String> customerParams) {
        return ResponseEntity.ok(utilityBillService.createUtilityBillLoan(
                userId, loanId, billCategoryId, utilityBillTypeId, customerParams));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<List<UserUtilityBill>> getUserUtilityBills(
            @PathVariable Long userId) {
        return ResponseEntity.ok(utilityBillService.getUserUtilityBills(userId));
    }

//    @DeleteMapping("/users/{userId}/types/{typeId}")
//    public ResponseEntity<Void> unsubscribeFromUtilityBill(
//            @PathVariable Long userId,
//            @PathVariable Long typeId) {
//        utilityBillService.deactivateUserUtilityBill(userId, typeId);
//        return ResponseEntity.ok().build();
//    }

    @PutMapping("/users/{userId}/types/{typeId}/mandate")
    public ResponseEntity<Void> updateUpiMandate(
            @PathVariable Long userId,
            @PathVariable Long typeId,
            @RequestParam Long loanId) {
        utilityBillService.updateLoanId(userId, typeId, loanId);
        return ResponseEntity.ok().build();
    }

//    @PutMapping("/loans/{loanId}/amount")
//    public ResponseEntity<Void> updateUtilityBillAmount(
//            @PathVariable Long loanId,
//            @RequestParam Double amount) {
//        utilityBillService.updateUtilityBillAmount(loanId, amount);
//        return ResponseEntity.ok().build();
//    }
} 