package com.tapup.user_bff.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CancelTransactionResponse;
import com.tapup.user_bff.dto.request.CancelTransactionRequest;
import com.tapup.user_bff.dto.request.CashClosureRequest;
import com.tapup.user_bff.dto.request.GetMessageStringRequest;
import com.tapup.user_bff.dto.response.GetTransactionsResponse;
import com.tapup.user_bff.dto.response.TransactionDetailResponse;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.service.LineOfCreditService;
import com.tapup.user_bff.service.TransactionService;
import com.tapup.user_bff.service.UserService;
import com.tapup.user_bff.utils.EmailService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static com.tapup.user_bff.constants.ApplicationConstant.INTERNAL_ERROR_MESSAGE;
import static com.tapup.user_bff.constants.ApplicationConstant.USER_NOT_ACTIVE;

@RestController
@Slf4j
@RequestMapping("/transactions")
public class TransactionController {

    private TransactionService transactionService;
    private LineOfCreditService lineOfCreditService;
    private final EmailService emailService;
    private final UserService userService;

    @Autowired
    private HttpSession session;

    @Autowired
    public TransactionController(TransactionService transactionService, LineOfCreditService lineOfCreditService,
                                 EmailService emailService, UserService userService) {
        this.transactionService = transactionService;
        this.lineOfCreditService = lineOfCreditService;
        this.emailService = emailService;
        this.userService = userService;
    }


    @GetMapping()
    public ResponseEntity getTransactions(@RequestParam(required = true) Map<String, String> queryParams) {
        try {
            Long id = (Long) session.getAttribute("id");

            User user = userService.findById(id);
            if(user.getIsActive() == null || user.getIsActive().equals(Boolean.FALSE))
                return ResponseEntity.status(401).body(BaseResponse.builder().data(USER_NOT_ACTIVE).build());

            log.info("TransactionController getTransactions user Id : {}, queryParams : {}", id, queryParams);
            GetTransactionsResponse response =  transactionService.getTransactionsResponse(id, queryParams);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Transactions",
                e,
                "production-server-1",
                "Production",
                "TransactionController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/getBy/{transactionId}")
    public ResponseEntity getTransactionById(@PathVariable("transactionId") Long transactionId) {
        try {
            Long id = (Long) session.getAttribute("id");
            log.info("getTransactionById : {} ", transactionId);
            TransactionDetailResponse response =  transactionService.getTransactionDetail(id, transactionId);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("getTransactionById Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Transaction By ID",
                e,
                "production-server-1",
                "Production",
                "TransactionController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (JsonProcessingException e) {
            log.error("getTransactionById Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Transaction By ID - JSON Processing",
                e,
                "production-server-1",
                "Production",
                "TransactionController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR.value()).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @GetMapping("/recentCollectUsers")
    public ResponseEntity<?> getRecentCollectUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = (Long) session.getAttribute("id");
        Pageable pageable = PageRequest.of(page, size);
        Page<UserDto> userDtoPage = transactionService.getRecentCollectUsers(userId, pageable);
        Map<String, Object> response = new HashMap<>();
        response.put("users", userDtoPage.getContent());
        response.put("page", userDtoPage.getNumber());
        response.put("size", userDtoPage.getSize());
        response.put("totalElements", userDtoPage.getTotalElements());
        response.put("totalPages", userDtoPage.getTotalPages());
        response.put("hasNext", userDtoPage.hasNext());
        response.put("hasPrevious", userDtoPage.hasPrevious());
        return ResponseEntity.ok(BaseResponse.builder().data(response).build());
    }

    @GetMapping("/recentTransactionUsers")
    public ResponseEntity<?> getRecentTransactionUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam Map<String, String> params) {
        Long userId = (Long) session.getAttribute("id");
        Pageable pageable = PageRequest.of(page, size);
        Page<UserDto> userDtoPage = transactionService.getRecentTransactionUsers(userId, pageable, params);
        Map<String, Object> response = new HashMap<>();
        response.put("users", userDtoPage.getContent());
        response.put("page", userDtoPage.getNumber());
        response.put("size", userDtoPage.getSize());
        response.put("totalElements", userDtoPage.getTotalElements());
        response.put("totalPages", userDtoPage.getTotalPages());
        response.put("hasNext", userDtoPage.hasNext());
        response.put("hasPrevious", userDtoPage.hasPrevious());
        return ResponseEntity.ok(BaseResponse.builder().data(response).build());
    }


//    public ResponseEntity getSubRef(@PathVariable("email") String email) {
//            Long id = (Long) session.getAttribute("id");
//            log.info("TransactionController get subRef by email : {} ", email);
//            String response =  lineOfCreditService.getSubRefByEmail(email);
//            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
//    }

    @GetMapping("/cancelSubscription/{email}")
    public ResponseEntity cancelSubscription(@PathVariable("email") String email) {
        Long id = (Long) session.getAttribute("id");
        log.info("TransactionController cancel subscription by email : {} ", email);
        String response =  lineOfCreditService.cancelSubscription(email);
        return ResponseEntity.ok(BaseResponse.builder().data(response).build());
    }

    @PostMapping("/cashClosure")
    public ResponseEntity createSchedule(@RequestBody CashClosureRequest request) {
        try {
            Long id = (Long) session.getAttribute("id");
            log.info("Transaction controller Cash closure with loan Id : {} by user Id: {} ", request.getLoanId(), id);
            Loans response =  transactionService.settleTransactionByCash(request, id);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Cash Closure",
                e,
                "production-server-1",
                "Production",
                "TransactionController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/cancelTransaction")
    public ResponseEntity cancelSchedule(@RequestBody CancelTransactionRequest request) {
        try {
            Long id = (Long) session.getAttribute("id");
            log.info("Transaction controller cancel Transaction with loan Id : {} by user Id: {} ", request.getLoanId(), id);
            CancelTransactionResponse response =  transactionService.cancelTransaction(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Cancel Transaction",
                e,
                "production-server-1",
                "Production",
                "TransactionController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/getMessageString")
    public ResponseEntity getMessageString(@RequestBody GetMessageStringRequest request) {
        try {
            Long id = (Long) session.getAttribute("id");
            log.info("Transaction controller getMessageString with action: {} and loan Id: {} by user Id: {}",
                    request.getAction(), request.getLoanId(), id);
            String response = transactionService.getMessageString(request.getAction(), request.getLoanId());
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Message String",
                e,
                "production-server-1",
                "Production",
                "TransactionController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

}
